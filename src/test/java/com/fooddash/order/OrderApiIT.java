package com.fooddash.order;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fooddash.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Placing and reading orders against the seed data. Each test is rolled back afterwards. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class OrderApiIT {

  static final String KACCHI_HOUSE = "d0000000-0000-4000-8000-000000000001";
  static final String OLD_TOWN_BIRYANI = "d0000000-0000-4000-8000-000000000002";
  static final String KACCHI = "e0000000-0000-4000-8000-000000000001";
  static final String FIRNI_UNAVAILABLE = "e0000000-0000-4000-8000-000000000004";
  static final String OTHER_CUSTOMERS_ORDER = "44444444-4444-4444-8444-444444444444";
  static final String PLACED_ORDER = "11111111-1111-4111-8111-111111111111";
  static final String PICKED_UP_ORDER = "22222222-2222-4222-8222-222222222222";

  @Autowired MockMvc mvc;

  static String order(String restaurantId, String menuItemId, int quantity, String phone) {
    return order(restaurantId, menuItemId, quantity, phone, "Dhanmondi");
  }

  static String order(
      String restaurantId, String menuItemId, int quantity, String phone, String area) {
    return order(restaurantId, menuItemId, quantity, phone, area, null);
  }

  static String order(
      String restaurantId,
      String menuItemId,
      int quantity,
      String phone,
      String area,
      String discountCode) {
    return """
        { "restaurantId": "%s",
          "items": [ { "menuItemId": "%s", "quantity": %d } ],
          "deliveryAddress": { "line1": "House 12, Road 5", "area": "%s", "phone": "%s" },
          "discountCode": %s }
        """
        .formatted(
            restaurantId,
            menuItemId,
            quantity,
            area,
            phone,
            discountCode == null ? "null" : "\"" + discountCode + "\"");
  }

  @Test
  void placeOrder_returns201WithLocation_andARetryWithTheSameKeyReturnsTheSameOrder()
      throws Exception {
    String body = order(KACCHI_HOUSE, KACCHI, 2, "+8801712345678");
    String first =
        mvc.perform(
                post("/api/v1/orders")
                    .header("Idempotency-Key", "key-1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", startsWith("/api/v1/orders/")))
            .andExpect(jsonPath("$.status").value("PAID"))
            .andExpect(jsonPath("$.subtotal").value("700.00"))
            .andExpect(jsonPath("$.deliveryFee").value("0.00"))
            .andExpect(jsonPath("$.total").value("700.00"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String orderId = JsonPath.read(first, "$.id");

    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(orderId));
  }

  @Test
  void sameKeyForADifferentOrder_isRejected() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 1, "+8801712345678")))
        .andExpect(status().isCreated());

    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 3, "+8801712345678")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.title").value("Idempotency key reused"));
  }

  @Test
  void orderFromAClosedRestaurant_returns422ProblemDetails() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-3")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(OLD_TOWN_BIRYANI, KACCHI, 1, "+8801712345678")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("https://fooddash.example/problems/restaurant-closed"))
        .andExpect(jsonPath("$.status").value(422));
  }

  @Test
  void unavailableItem_returns422() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-4")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, FIRNI_UNAVAILABLE, 1, "+8801712345678")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.title").value("Menu item unavailable"));
  }

  @Test
  void deliveryFee_dependsOnTheRoadDistance() throws Exception {
    // Dhanmondi Kacchi House to Gulshan is 7.8 km by road: 60 taka for items under 500.
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-distance")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 1, "+8801712345678", "Gulshan")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.deliveryFee").value("60.00"))
        .andExpect(jsonPath("$.total").value("410.00"));
  }

  @Test
  void addressTooFarAway_returns422() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-far")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 1, "+8801712345678", "Uttara")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.title").value("Too far to deliver"));
  }

  @Test
  void areaNotServed_returns422() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-area")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 1, "+8801712345678", "Narayanganj")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.title").value("Area not served"));
  }

  @Test
  void discountCode_takesItsShareOffTheItems() throws Exception {
    // WELCOME20 on 350 taka of items is 70 off; Dhanmondi to Dhanmondi costs 30.
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    order(KACCHI_HOUSE, KACCHI, 1, "+8801712345678", "Dhanmondi", "WELCOME20")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.discount").value("70.00"))
        .andExpect(jsonPath("$.deliveryFee").value("30.00"))
        .andExpect(jsonPath("$.total").value("310.00"));
  }

  @Test
  void unknownDiscountCode_returns422() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-no-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 1, "+8801712345678", "Dhanmondi", "FREEFOOD")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.title").value("Unknown discount code"));
  }

  @Test
  void invalidFields_areListedInTheProblem() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .header("Idempotency-Key", "key-5")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 0, "01712345678")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.errors", hasSize(2)));
  }

  @Test
  void missingIdempotencyKey_returns400() throws Exception {
    mvc.perform(
            post("/api/v1/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(KACCHI_HOUSE, KACCHI, 1, "+8801712345678")))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anotherCustomersOrder_looksNotFound() throws Exception {
    mvc.perform(get("/api/v1/orders/" + OTHER_CUSTOMERS_ORDER))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.title").value("Order not found"));
  }

  @Test
  void cancelBeforePickup_returnsTheCancelledOrder() throws Exception {
    mvc.perform(post("/api/v1/orders/" + PLACED_ORDER + "/cancel"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CANCELLED"));
  }

  @Test
  void cancelAfterPickup_returns409() throws Exception {
    mvc.perform(post("/api/v1/orders/" + PICKED_UP_ORDER + "/cancel"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.type").value("https://fooddash.example/problems/order-picked-up"));
  }

  @Test
  void cancelAnotherCustomersOrder_looksNotFound() throws Exception {
    mvc.perform(post("/api/v1/orders/" + OTHER_CUSTOMERS_ORDER + "/cancel"))
        .andExpect(status().isNotFound());
  }
}
