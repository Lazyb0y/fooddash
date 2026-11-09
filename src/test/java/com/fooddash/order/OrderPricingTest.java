package com.fooddash.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderPricingTest {

  @Mock DistanceService distances; // stands in for the maps API
  @Mock DiscountCodeRepository discountCodes; // stands in for the database

  OrderPricing pricing;

  @BeforeEach
  void setUp() {
    // The fee rules are our own plain code: use the real thing, don't mock it.
    pricing = new OrderPricing(distances, new DeliveryFeePolicy(), discountCodes);
  }

  @Test
  void fee_usesTheRoadDistanceFromTheMapsService() {
    // Arrange
    when(distances.roadMetres("Dhanmondi", "Gulshan")).thenReturn(7_800);

    // Act
    PriceQuote quote = pricing.quote("Dhanmondi", "Gulshan", new BigDecimal("300.00"), null);

    // Assert
    assertEquals(new BigDecimal("60.00"), quote.deliveryFee());
    assertEquals(new BigDecimal("0.00"), quote.discount());
  }

  @Test
  void discountCode_isFoundWhateverItsCase() {
    when(distances.roadMetres("Dhanmondi", "Dhanmondi")).thenReturn(1_500);
    DiscountCode welcome20 =
        new DiscountCode("WELCOME20", 20, new BigDecimal("100.00"), new BigDecimal("300.00"));
    when(discountCodes.findByCodeAndActiveTrue("WELCOME20")).thenReturn(Optional.of(welcome20));

    PriceQuote quote =
        pricing.quote("Dhanmondi", "Dhanmondi", new BigDecimal("400.00"), "welcome20");

    assertEquals(new BigDecimal("80.00"), quote.discount());
  }
}
