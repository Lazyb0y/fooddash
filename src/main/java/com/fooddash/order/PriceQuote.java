package com.fooddash.order;

import java.math.BigDecimal;

/** What delivery adds to an order's items, and what a discount code takes off them. */
public record PriceQuote(BigDecimal deliveryFee, BigDecimal discount) {}
