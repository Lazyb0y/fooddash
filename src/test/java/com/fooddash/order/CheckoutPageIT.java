package com.fooddash.order;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fooddash.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The checkout pages, through Spring's MockMvc: no browser. The E2E test drives a real one. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class CheckoutPageIT {

  static final String KACCHI_HOUSE = "d0000000-0000-4000-8000-000000000001";
  static final String KACCHI = "e0000000-0000-4000-8000-000000000001";

  @Autowired MockMvc mvc;

  @Test
  void menuPage_showsTheOrderForm() throws Exception {
    mvc.perform(get("/restaurants/" + KACCHI_HOUSE))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("name=\"qty-" + KACCHI + "\"")))
        .andExpect(content().string(containsString("Place order")));
  }

  @Test
  void placingAnOrder_redirectsToItsConfirmationPage() throws Exception {
    String location =
        mvc.perform(
                post("/restaurants/" + KACCHI_HOUSE + "/checkout")
                    .param("qty-" + KACCHI, "1")
                    .param("line1", "House 12, Road 5")
                    .param("area", "Dhanmondi")
                    .param("phone", "+8801712345678")
                    .param("idempotencyKey", "page-key-1"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/orders/*"))
            .andReturn()
            .getResponse()
            .getRedirectedUrl();

    mvc.perform(get(location))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Order placed")))
        .andExpect(content().string(containsString("৳380.00")));
  }

  @Test
  void noItems_showsTheFormAgainWithTheProblem() throws Exception {
    mvc.perform(
            post("/restaurants/" + KACCHI_HOUSE + "/checkout")
                .param("line1", "House 12, Road 5")
                .param("area", "Dhanmondi")
                .param("phone", "+8801712345678")
                .param("idempotencyKey", "page-key-2"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Choose at least one item.")))
        .andExpect(content().string(containsString("value=\"House 12, Road 5\"")));
  }
}
