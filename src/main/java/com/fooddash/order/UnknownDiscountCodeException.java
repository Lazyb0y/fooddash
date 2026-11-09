package com.fooddash.order;

import com.fooddash.shared.BusinessRuleException;

public class UnknownDiscountCodeException extends BusinessRuleException {

  UnknownDiscountCodeException(String code) {
    super(
        "unknown-discount-code",
        "Unknown discount code",
        "There is no discount code " + code + ", or it can no longer be used.");
  }
}
