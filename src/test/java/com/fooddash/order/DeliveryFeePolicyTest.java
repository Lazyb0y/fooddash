package com.fooddash.order;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DeliveryFeePolicyTest {

  private final DeliveryFeePolicy policy = new DeliveryFeePolicy();

  @Test
  void nearbyOrder_paysTheLowestFee() {
    assertEquals(new BigDecimal("30.00"), policy.feeFor(new BigDecimal("300.00"), 1_500));
  }

  @Test
  void orderFiveKilometresAway_paysTheMiddleFee() {
    assertEquals(new BigDecimal("45.00"), policy.feeFor(new BigDecimal("300.00"), 5_000));
  }

  @Test
  void largeOrder_getsFreeDelivery() {
    assertEquals(new BigDecimal("0.00"), policy.feeFor(new BigDecimal("800.00"), 5_000));
  }
}
