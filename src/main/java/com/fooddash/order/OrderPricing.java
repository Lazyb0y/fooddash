package com.fooddash.order;

import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Prices an order: the delivery fee by road distance, and the discount from a code. The distance
 * and the discount codes come in through the constructor, so a unit test can replace them.
 */
@Component
public class OrderPricing {

  private final DistanceService distances;
  private final DeliveryFeePolicy deliveryFees;
  private final DiscountCodeRepository discountCodes;

  OrderPricing(
      DistanceService distances,
      DeliveryFeePolicy deliveryFees,
      DiscountCodeRepository discountCodes) {
    this.distances = distances;
    this.deliveryFees = deliveryFees;
    this.discountCodes = discountCodes;
  }

  /**
   * The delivery fee and discount for items costing itemsTotal, from a restaurant in one area to an
   * address in another. The discount code is optional: null or blank means none.
   */
  public PriceQuote quote(
      String restaurantArea, String deliveryArea, BigDecimal itemsTotal, String discountCode) {
    int roadMetres = distances.roadMetres(restaurantArea, deliveryArea);
    return new PriceQuote(
        deliveryFees.feeFor(itemsTotal, roadMetres), discountFor(discountCode, itemsTotal));
  }

  private BigDecimal discountFor(String code, BigDecimal itemsTotal) {
    if (code == null || code.isBlank()) {
      return new BigDecimal("0.00");
    }
    return discountCodes
        .findByCodeAndActiveTrue(code.strip().toUpperCase(Locale.ROOT))
        .orElseThrow(() -> new UnknownDiscountCodeException(code))
        .discountOn(itemsTotal);
  }
}
