package com.fooddash.order;

import com.fooddash.shared.Money;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * How much delivery costs. The fee depends on the road distance from the restaurant:
 *
 * <ul>
 *   <li>up to 3 km: 30 taka
 *   <li>over 3 km, up to 6 km: 45 taka
 *   <li>over 6 km, up to 10 km: 60 taka
 *   <li>over 10 km: FoodDash doesn't deliver
 * </ul>
 *
 * <p>Delivery is free when the items cost 500 taka or more, before any discount.
 */
@Component
public class DeliveryFeePolicy {

  static final int MAX_ROAD_METRES = 10_000;
  static final BigDecimal FREE_DELIVERY_FROM = new BigDecimal("500.00");

  /** The delivery fee for items costing itemsTotal, delivered roadMetres away by road. */
  public BigDecimal feeFor(BigDecimal itemsTotal, int roadMetres) {
    if (roadMetres < 0) {
      throw new IllegalArgumentException("roadMetres can't be negative: " + roadMetres);
    }
    if (roadMetres > MAX_ROAD_METRES) {
      throw new TooFarToDeliverException(roadMetres, MAX_ROAD_METRES);
    }
    if (Money.isAtLeast(itemsTotal, FREE_DELIVERY_FROM)) {
      return new BigDecimal("0.00");
    }
    if (roadMetres <= 3_000) {
      return new BigDecimal("30.00");
    }
    if (roadMetres <= 6_000) {
      return new BigDecimal("45.00");
    }
    return new BigDecimal("60.00");
  }
}
