package com.fooddash.order;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface DiscountCodeRepository extends JpaRepository<DiscountCode, Long> {

  /** The code, if it exists and can still be used. */
  Optional<DiscountCode> findByCodeAndActiveTrue(String code);
}
