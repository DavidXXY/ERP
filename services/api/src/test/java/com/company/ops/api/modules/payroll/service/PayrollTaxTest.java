package com.company.ops.api.modules.payroll.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PayrollTaxTest {

  private static final BigDecimal THRESHOLD = new BigDecimal("5000");

  @Test
  void usesSevenLevelMonthlyWithholdingTable() {
    assertThat(PayrollService.calcTax(new BigDecimal("8000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("90.00");
    assertThat(PayrollService.calcTax(new BigDecimal("17000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("990.00");
    assertThat(PayrollService.calcTax(new BigDecimal("30000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("3590.00");
    assertThat(PayrollService.calcTax(new BigDecimal("40000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("6090.00");
    assertThat(PayrollService.calcTax(new BigDecimal("60000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("12090.00");
    assertThat(PayrollService.calcTax(new BigDecimal("85000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("20840.00");
    assertThat(PayrollService.calcTax(new BigDecimal("110000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("32090.00");
  }

  @Test
  void socialInsuranceAndThresholdReduceTaxableIncome() {
    assertThat(PayrollService.calcTax(new BigDecimal("10000"), new BigDecimal("1050"), THRESHOLD))
        .isEqualByComparingTo("185.00");
    assertThat(PayrollService.calcTax(new BigDecimal("5000"), BigDecimal.ZERO, THRESHOLD))
        .isEqualByComparingTo("0.00");
  }
}
