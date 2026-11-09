package com.fooddash.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fooddash.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** The discount-code query against a real MySQL 8.4: what a Mockito stub can't tell us. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class DiscountCodeRepositoryIT {

  @Autowired DiscountCodeRepository discountCodes;

  @Test
  void activeCode_isFound() {
    assertThat(discountCodes.findByCodeAndActiveTrue("WELCOME20")).isPresent();
  }

  @Test
  void endedCode_isNotFound() {
    assertThat(discountCodes.findByCodeAndActiveTrue("MONSOON25")).isEmpty();
  }

  @Test
  void codeLookup_ignoresCase_inMySql() {
    // MySQL's default collation (utf8mb4_0900_ai_ci) ignores case, so this finds WELCOME20.
    // H2 compares case-sensitively and finds nothing: a test on another database answers
    // a different question.
    assertThat(discountCodes.findByCodeAndActiveTrue("welcome20")).isPresent();
  }
}
