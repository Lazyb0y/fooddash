package com.fooddash.order;

import com.fooddash.customer.CurrentCustomer;
import com.fooddash.customer.Customer;
import com.fooddash.menu.MenuItem;
import com.fooddash.menu.MenuService;
import com.fooddash.payment.PaymentDeclinedException;
import com.fooddash.payment.PaymentGateway;
import com.fooddash.payment.PaymentResult;
import com.fooddash.restaurant.Restaurant;
import com.fooddash.restaurant.RestaurantClosedException;
import com.fooddash.restaurant.RestaurantService;
import com.fooddash.rider.Rider;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The order rules: placing, reading, cancelling and assigning orders. */
@Service
public class OrderService {

  /** A rider carries at most this many orders at a time. */
  static final int MAX_ACTIVE_ORDERS_PER_RIDER = 3;

  private static final Set<OrderStatus> ACTIVE =
      EnumSet.of(OrderStatus.PLACED, OrderStatus.PAID, OrderStatus.PICKED_UP);

  private final OrderRepository orders;
  private final IdempotencyRecordRepository idempotencyKeys;
  private final RestaurantService restaurantService;
  private final MenuService menuService;
  private final DistanceService distances;
  private final DeliveryFeePolicy deliveryFeePolicy;
  private final DiscountCodeRepository discountCodes;
  private final PaymentGateway paymentGateway;
  private final CurrentCustomer currentCustomer;
  private final Clock clock;

  OrderService(
      OrderRepository orders,
      IdempotencyRecordRepository idempotencyKeys,
      RestaurantService restaurantService,
      MenuService menuService,
      DistanceService distances,
      DeliveryFeePolicy deliveryFeePolicy,
      DiscountCodeRepository discountCodes,
      PaymentGateway paymentGateway,
      CurrentCustomer currentCustomer,
      Clock clock) {
    this.orders = orders;
    this.idempotencyKeys = idempotencyKeys;
    this.restaurantService = restaurantService;
    this.menuService = menuService;
    this.distances = distances;
    this.deliveryFeePolicy = deliveryFeePolicy;
    this.discountCodes = discountCodes;
    this.paymentGateway = paymentGateway;
    this.currentCustomer = currentCustomer;
    this.clock = clock;
  }

  /**
   * Places and pays for an order. A retry with the same Idempotency-Key returns the order it
   * already created instead of creating and charging a second one.
   */
  @Transactional
  public Order place(PlaceOrderRequest request, String idempotencyKey) {
    if (idempotencyKey.isBlank() || idempotencyKey.length() > 64) {
      throw new IllegalArgumentException(
          "Idempotency-Key must be 1 to 64 characters, e.g. a UUID.");
    }
    String fingerprint = request.fingerprint();
    Optional<IdempotencyRecord> earlier = idempotencyKeys.findById(idempotencyKey);
    if (earlier.isPresent()) {
      if (!earlier.get().sameRequest(fingerprint)) {
        throw new IdempotencyKeyReusedException();
      }
      return detailed(earlier.get().getOrder().getPublicId());
    }

    Restaurant restaurant = restaurantService.get(request.restaurantId());
    if (!restaurant.isOpen()) {
      throw new RestaurantClosedException(restaurant.getName());
    }
    Map<UUID, MenuItem> menuItems =
        menuService.itemsForOrder(
            restaurant,
            request.items().stream().map(PlaceOrderRequest.OrderLine::menuItemId).toList());

    PlaceOrderRequest.Address address = request.deliveryAddress();
    int roadMetres = distances.roadMetres(restaurant.getArea(), address.area());
    Order order =
        Order.place(
            currentCustomer.get(),
            restaurant,
            new DeliveryAddress(address.line1(), address.area(), address.phone()),
            Instant.now(clock));
    request
        .items()
        .forEach(line -> order.addItem(menuItems.get(line.menuItemId()), line.quantity()));
    BigDecimal itemsTotal = order.itemsTotal();
    order.price(
        deliveryFeePolicy.feeFor(itemsTotal, roadMetres),
        discountFor(request.discountCode(), itemsTotal));
    orders.save(order);

    PaymentResult payment =
        paymentGateway.charge(order.getPublicId(), order.getTotal(), idempotencyKey);
    if (!payment.approved()) {
      throw new PaymentDeclinedException(payment.declineReason());
    }
    order.markPaid();
    idempotencyKeys.save(
        new IdempotencyRecord(idempotencyKey, fingerprint, order, Instant.now(clock)));
    return order;
  }

  /** One of the current customer's orders; anyone else's is reported as not found. */
  @Transactional(readOnly = true)
  public Order get(UUID id) {
    return ownOrder(id);
  }

  /** Cancels an order before a rider picks it up, refunding it if it was paid. */
  @Transactional
  public Order cancel(UUID id) {
    Order order = ownOrder(id);
    switch (order.getStatus()) {
      case CANCELLED -> {
        return order;
      }
      case PICKED_UP, DELIVERED -> throw new OrderAlreadyPickedUpException(id);
      case PAID -> paymentGateway.refund(order.getPublicId(), order.getTotal());
      case PLACED -> {}
    }
    order.markCancelled();
    return order;
  }

  /** Gives the order to this rider, unless another rider already took it. */
  @Transactional
  public Order assignRider(UUID orderId, Rider rider) {
    // Lock the order row first: a second rider accepting at the same moment waits here, then sees
    // this rider and gets 409, instead of both riders being told the order is theirs.
    orders.findForUpdateByPublicId(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    Order order = detailed(orderId);
    if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
      throw OrderNotAssignableException.finished(orderId, order.getStatus());
    }
    if (order.getRider() != null) {
      if (order.getRider().getId().equals(rider.getId())) {
        return order;
      }
      throw OrderNotAssignableException.alreadyTaken(orderId);
    }
    // The count isn't locked: one rider accepting two orders in the same instant could reach four.
    if (orders.countByRiderAndStatusIn(rider, ACTIVE) >= MAX_ACTIVE_ORDERS_PER_RIDER) {
      throw OrderNotAssignableException.riderAtFullLoad(
          rider.getPublicId(), MAX_ACTIVE_ORDERS_PER_RIDER);
    }
    order.assignRider(rider);
    return order;
  }

  /**
   * A restaurant's latest orders, newest first, for its staff. Until sign-in (Class 10) anyone can
   * read them. The query loads each order's customer too: one query, not one more per order.
   */
  @Transactional(readOnly = true)
  public List<RestaurantOrderResponse> latestForRestaurant(UUID restaurantId, int limit) {
    Restaurant restaurant = restaurantService.get(restaurantId);
    return orders.findLatestWithCustomer(restaurant, Limit.of(limit)).stream()
        .map(RestaurantOrderResponse::from)
        .toList();
  }

  /** The discount a code gives on items costing itemsTotal; none without a code. */
  private BigDecimal discountFor(String code, BigDecimal itemsTotal) {
    if (code == null || code.isBlank()) {
      return new BigDecimal("0.00");
    }
    return discountCodes
        .findByCodeAndActiveTrue(code.strip().toUpperCase(Locale.ROOT))
        .orElseThrow(() -> new UnknownDiscountCodeException(code))
        .discountOn(itemsTotal);
  }

  private Order ownOrder(UUID id) {
    Customer me = currentCustomer.get();
    return orders
        .findDetailedByPublicId(id)
        .filter(order -> order.getCustomer().getId().equals(me.getId()))
        .orElseThrow(() -> new OrderNotFoundException(id));
  }

  private Order detailed(UUID id) {
    return orders.findDetailedByPublicId(id).orElseThrow(() -> new OrderNotFoundException(id));
  }
}
