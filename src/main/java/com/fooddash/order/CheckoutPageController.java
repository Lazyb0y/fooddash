package com.fooddash.order;

import com.fooddash.menu.MenuService;
import com.fooddash.shared.ApiException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The checkout pages: the order form on a restaurant's menu page posts here, and a placed order
 * gets a confirmation page. The same rules as the API apply: OrderService places the order.
 */
@Controller
class CheckoutPageController {

  private final OrderService orderService;
  private final MenuService menuService;
  private final Validator validator;

  CheckoutPageController(OrderService orderService, MenuService menuService, Validator validator) {
    this.orderService = orderService;
    this.menuService = menuService;
    this.validator = validator;
  }

  @PostMapping("/restaurants/{id}/checkout")
  String checkout(@PathVariable UUID id, @RequestParam Map<String, String> form, Model model) {
    String key = form.getOrDefault("idempotencyKey", "");
    String problem;
    try {
      PlaceOrderRequest request = toRequest(id, form);
      problem = firstProblem(request);
      if (problem == null) {
        Order order = orderService.place(request, key);
        return "redirect:/orders/" + order.getPublicId();
      }
    } catch (NumberFormatException e) {
      problem = "Quantity: use a whole number.";
    } catch (ApiException | IllegalArgumentException e) {
      problem = e.getMessage();
    }
    // Show the form again with what the customer typed, and the reason it wasn't placed.
    model.addAttribute("menu", menuService.menuFor(id));
    model.addAttribute("form", form);
    model.addAttribute("checkoutKey", key);
    model.addAttribute("error", problem);
    return "menu";
  }

  @GetMapping("/orders/{id}")
  String order(@PathVariable UUID id, Model model) {
    Order order = orderService.get(id);
    model.addAttribute("order", OrderResponse.from(order));
    model.addAttribute("restaurantName", order.getRestaurant().getName());
    return "order";
  }

  /** Quantities arrive as "qty-<menu item id>" fields; blank and 0 mean "not this item". */
  private static PlaceOrderRequest toRequest(UUID restaurantId, Map<String, String> form) {
    List<PlaceOrderRequest.OrderLine> lines = new ArrayList<>();
    form.forEach(
        (name, value) -> {
          if (name.startsWith("qty-") && !value.isBlank()) {
            int quantity = Integer.parseInt(value.strip());
            if (quantity != 0) {
              lines.add(
                  new PlaceOrderRequest.OrderLine(UUID.fromString(name.substring(4)), quantity));
            }
          }
        });
    String code = form.getOrDefault("discountCode", "").strip();
    return new PlaceOrderRequest(
        restaurantId,
        lines,
        new PlaceOrderRequest.Address(
            form.getOrDefault("line1", "").strip(),
            form.getOrDefault("area", "").strip(),
            form.getOrDefault("phone", "").strip()),
        code.isEmpty() ? null : code);
  }

  /** The first broken field rule, in words a customer understands; null if there is none. */
  private String firstProblem(PlaceOrderRequest request) {
    if (request.items().isEmpty()) {
      return "Choose at least one item.";
    }
    return validator.validate(request).stream()
        .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
        .map(CheckoutPageController::describe)
        .findFirst()
        .orElse(null);
  }

  private static String describe(ConstraintViolation<PlaceOrderRequest> violation) {
    String field = violation.getPropertyPath().toString();
    String label =
        switch (field) {
          case "deliveryAddress.line1" -> "Address";
          case "deliveryAddress.area" -> "Area";
          case "deliveryAddress.phone" -> "Phone";
          case "discountCode" -> "Discount code";
          default -> "Quantity";
        };
    return label + ": " + violation.getMessage() + ".";
  }
}
