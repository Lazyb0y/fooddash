package com.fooddash.order;

import com.fooddash.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A discount code: percentOff of the items total, rounded down to whole taka, at most maxDiscount,
 * once the items cost at least minimumOrder. The discount never touches the delivery fee.
 */
@Entity
@Table(name = "discount_code")
public class DiscountCode {

  private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 20)
  private String code;

  @Column(name = "percent_off", nullable = false)
  private int percentOff;

  @Column(name = "max_discount", nullable = false, precision = 10, scale = 2)
  private BigDecimal maxDiscount;

  @Column(name = "minimum_order", nullable = false, precision = 10, scale = 2)
  private BigDecimal minimumOrder;

  @Column(nullable = false)
  private boolean active;

  protected DiscountCode() {}

  DiscountCode(String code, int percentOff, BigDecimal maxDiscount, BigDecimal minimumOrder) {
    this.code = code;
    this.percentOff = percentOff;
    this.maxDiscount = maxDiscount;
    this.minimumOrder = minimumOrder;
    this.active = true;
  }

  /** The discount on items costing itemsTotal; refused below the code's minimum order. */
  BigDecimal discountOn(BigDecimal itemsTotal) {
    if (!Money.isAtLeast(itemsTotal, minimumOrder)) {
      throw new OrderTooSmallForCodeException(code, minimumOrder, itemsTotal);
    }
    BigDecimal discount =
        itemsTotal
            .multiply(BigDecimal.valueOf(percentOff))
            .divide(ONE_HUNDRED, 0, RoundingMode.DOWN)
            .setScale(2);
    return Money.isMoreThan(discount, maxDiscount) ? maxDiscount : discount;
  }

  public String getCode() {
    return code;
  }
}
