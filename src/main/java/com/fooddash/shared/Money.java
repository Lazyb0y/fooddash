package com.fooddash.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Taka amounts travel as strings with two decimals ("250.00"), never as floating-point numbers. */
public final class Money {

  private Money() {}

  public static String format(BigDecimal amount) {
    return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
  }

  /** True if amount is more than other. */
  public static boolean isMoreThan(BigDecimal amount, BigDecimal other) {
    return amount.compareTo(other) > 0;
  }

  /** True if amount is at least threshold: 500.00 is at least 500.00. */
  public static boolean isAtLeast(BigDecimal amount, BigDecimal threshold) {
    return amount.compareTo(threshold) >= 0;
  }
}
