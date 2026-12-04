package com.company.ops.api.modules.finance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class BudgetDtos {

  private BudgetDtos() {}

  public record SaveBudgetRequest(
      @NotNull Integer fiscalYear,
      @NotBlank String scopeType,
      UUID scopeId,
      @NotBlank String accountCode,
      @NotNull @DecimalMin("0") BigDecimal amount) {}

  public record BudgetResponse(
      UUID id,
      Integer fiscalYear,
      String scopeType,
      UUID scopeId,
      String accountCode,
      BigDecimal amount,
      BigDecimal usedAmount,
      BigDecimal availableAmount) {}

  public record BudgetCheckResponse(
      boolean controlled,
      BigDecimal amount,
      BigDecimal usedAmount,
      BigDecimal availableAmount,
      LocalDate date) {}
}
