package com.fooddash.rider;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fooddash.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class RiderApiIT {

  static final String UNASSIGNED_ORDER = "33333333-3333-4333-8333-333333333333";
  static final String RIDER_A = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
  static final String RIDER_B = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb";

  @Autowired MockMvc mvc;

  static String rider(String riderId) {
    return "{ \"riderId\": \"" + riderId + "\" }";
  }

  /** Places a new paid order from Dhanmondi Kacchi House and returns its ID. */
  String placeOrder(String idempotencyKey) throws Exception {
    String body =
        """
        { "restaurantId": "d0000000-0000-4000-8000-000000000001",
          "items": [ { "menuItemId": "e0000000-0000-4000-8000-000000000001", "quantity": 1 } ],
          "deliveryAddress": { "line1": "House 12, Road 5", "area": "Dhanmondi",
                               "phone": "+8801712345678" } }
        """;
    String response =
        mvc.perform(
                post("/api/v1/orders")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(response, "$.id");
  }

  void accept(String orderId, String riderId, int expectedStatus) throws Exception {
    mvc.perform(
            post("/api/v1/orders/" + orderId + "/assignment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rider(riderId)))
        .andExpect(status().is(expectedStatus));
  }

  @Test
  void secondRider_getsAConflict() throws Exception {
    mvc.perform(
            post("/api/v1/orders/" + UNASSIGNED_ORDER + "/assignment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rider(RIDER_A)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.riderId").value(RIDER_A));

    mvc.perform(
            post("/api/v1/orders/" + UNASSIGNED_ORDER + "/assignment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rider(RIDER_B)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.title").value("Order already has a rider"));
  }

  @Test
  void sameRiderAcceptingTwice_isFine() throws Exception {
    for (int attempt = 0; attempt < 2; attempt++) {
      mvc.perform(
              post("/api/v1/orders/" + UNASSIGNED_ORDER + "/assignment")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(rider(RIDER_A)))
          .andExpect(status().isOk());
    }
  }

  @Test
  void riderCarryingThreeOrders_cannotAcceptAFourth() throws Exception {
    // Rider A already carries one picked-up order in the demo data.
    accept(UNASSIGNED_ORDER, RIDER_A, 200);
    accept(placeOrder("load-1"), RIDER_A, 200);

    mvc.perform(
            post("/api/v1/orders/" + placeOrder("load-2") + "/assignment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rider(RIDER_A)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.title").value("Rider at full load"));
  }

  @Test
  void unknownRider_returns404() throws Exception {
    mvc.perform(
            post("/api/v1/orders/" + UNASSIGNED_ORDER + "/assignment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rider(UUID.randomUUID().toString())))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.title").value("Rider not found"));
  }
}
