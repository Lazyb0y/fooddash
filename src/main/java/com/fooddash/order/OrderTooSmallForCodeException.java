package com.fooddash.order;

import com.fooddash.shared.BusinessRuleException;
import com.fooddash.shared.Money;
import java.math.BigDecimal;

public class OrderTooSmallForCodeException extends BusinessRuleException {

  OrderTooSmallForCodeException(String code, BigDecimal minimumOrder, BigDecimal itemsTotal) {
    super(
        "order-too-small-for-code",
        "Order too small for this code",
        code
            + " needs items worth at least "
            + Money.format(minimumOrder)
            + " taka; these cost "
            + Money.format(itemsTotal)
            + ".");
  }
}
