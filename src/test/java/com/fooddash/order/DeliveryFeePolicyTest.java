package com.fooddash.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

  @ParameterizedTest(name = "{0} m costs {1}")
  @CsvSource({
    "0, 30.00",
    "3000, 30.00",
    "3001, 45.00",
    "6000, 45.00",
    "6001, 60.00",
    "10000, 60.00"
  })
  void fee_followsTheDistanceTiers(int roadMetres, String expectedFee) {
    // Arrange: items under the free-delivery threshold
    BigDecimal itemsTotal = new BigDecimal("300.00");

    // Act
    BigDecimal fee = policy.feeFor(itemsTotal, roadMetres);

    // Assert
    assertEquals(new BigDecimal(expectedFee), fee, "fee for " + roadMetres + " m");
  }

  @ParameterizedTest(name = "items of {0} pay {1} for delivery")
  @CsvSource({"499.99, 30.00", "500.00, 0.00"})
  void delivery_isFreeFrom500TakaOfItems(String itemsTotal, String expectedFee) {
    BigDecimal fee = policy.feeFor(new BigDecimal(itemsTotal), 1_500);

    assertEquals(new BigDecimal(expectedFee), fee, "fee for items of " + itemsTotal);
  }

  @Test
  void addressBeyondTenKilometres_isNotDelivered() {
    assertThrows(
        TooFarToDeliverException.class, () -> policy.feeFor(new BigDecimal("300.00"), 10_001));
  }
}
