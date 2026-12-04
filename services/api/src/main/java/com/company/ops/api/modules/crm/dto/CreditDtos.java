package com.company.ops.api.modules.crm.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public final class CreditDtos {
  private CreditDtos() {}

  public record CreditInfoResponse(
      UUID customerId, String customerName, BigDecimal creditLimit, boolean creditBlocked,
      BigDecimal outstandingReceivables, BigDecimal openOrderAmount, BigDecimal totalExposure
  ) {}

  public record SetCreditLimitRequest(
      @NotNull @DecimalMin("0") BigDecimal creditLimit,
      boolean creditBlocked
  ) {}

  public record DecideCreditLimitRequest(
      @jakarta.validation.constraints.NotBlank String decision,
      @jakarta.validation.constraints.Size(max = 500) String comment) {}

  public record CreditLimitRequestResponse(
      UUID id, UUID customerId, BigDecimal oldCreditLimit, BigDecimal newCreditLimit,
      boolean oldBlocked, boolean newBlocked, String reason, String status, String applicant,
      String approvedBy, java.time.OffsetDateTime approvedAt, String approvalComment,
      java.time.OffsetDateTime createdAt) {}
}