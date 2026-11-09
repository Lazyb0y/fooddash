package com.fooddash.shared;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

  @Test
  void anAmount_isAtLeastItself() {
    assertTrue(Money.isAtLeast(new BigDecimal("500.00"), new BigDecimal("500.00")));
  }

  @Test
  void anAmount_isNotMoreThanItself() {
    assertFalse(Money.isMoreThan(new BigDecimal("500.00"), new BigDecimal("500.00")));
  }
}
