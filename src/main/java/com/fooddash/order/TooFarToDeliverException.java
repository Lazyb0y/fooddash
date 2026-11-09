package com.fooddash.order;

import com.fooddash.shared.BusinessRuleException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class TooFarToDeliverException extends BusinessRuleException {

  TooFarToDeliverException(int roadMetres, int maxRoadMetres) {
    super(
        "too-far-to-deliver",
        "Too far to deliver",
        "FoodDash delivers up to "
            + kilometres(maxRoadMetres)
            + " km by road; this address is "
            + kilometres(roadMetres)
            + " km away.");
  }

  /** 10500 metres reads "10.5", 10000 reads "10". */
  private static String kilometres(int metres) {
    return BigDecimal.valueOf(metres, 3)
        .setScale(1, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString();
  }
}
