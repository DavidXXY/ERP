package com.company.ops.api.modules.procurement.dto;

import java.math.BigDecimal;
import java.util.UUID;

public final class PurchaseAccrualDtos {
  private PurchaseAccrualDtos() {}

  /** 暂估预览行：status 为 PENDING / ACCRUED / REVERSED。 */
  public record AccrualView(
      UUID receiptId,
      String receiptCode,
      UUID orderId,
      String orderCode,
      UUID supplierId,
      UUID partId,
      BigDecimal qualifiedQty,
      BigDecimal accrualQty,
      BigDecimal grossAmount,
      BigDecimal netAmount,
      String status,
      UUID accrualId,
      UUID voucherId) {}

  public record AccrualSummary(
      String period,
      int created,
      int skipped,
      int reversed,
      BigDecimal amount) {}

  public record AccrualPostRequest(Integer year, Integer month) {}
}
