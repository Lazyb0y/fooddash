package com.fooddash.order;

import com.fooddash.shared.BusinessRuleException;

public class DeliveryAreaNotServedException extends BusinessRuleException {

  DeliveryAreaNotServedException(String area) {
    super("area-not-served", "Area not served", "FoodDash doesn't deliver to " + area + " yet.");
  }
}
