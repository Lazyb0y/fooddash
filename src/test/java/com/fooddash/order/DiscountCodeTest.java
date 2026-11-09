package com.fooddash.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DiscountCodeTest {

  private final DiscountCode welcome20 =
      new DiscountCode("WELCOME20", 20, new BigDecimal("100.00"), new BigDecimal("300.00"));

  @Test
  void code_takesItsPercentageOffTheItems() {
    assertEquals(new BigDecimal("80.00"), welcome20.discountOn(new BigDecimal("400.00")));
  }

  @Test
  void discount_isCappedForLargeOrders() {
    assertEquals(new BigDecimal("100.00"), welcome20.discountOn(new BigDecimal("900.00")));
  }

  @Test
  void itemsOfExactlyTheMinimum_canUseTheCode() {
    assertEquals(new BigDecimal("60.00"), welcome20.discountOn(new BigDecimal("300.00")));
  }

  @Test
  void smallOrder_cannotUseTheCode() {
    assertThrows(
        OrderTooSmallForCodeException.class, () -> welcome20.discountOn(new BigDecimal("250.00")));
  }
}
