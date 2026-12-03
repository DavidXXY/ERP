package com.company.ops.api.modules.office.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class UnifiedApprovalDtos {
  private UnifiedApprovalDtos() {}

  /** 统一审批待办：把 OA、项目立项、报价、合同变更四类待办收敛成一个读模型。 */
  public record UnifiedApprovalItem(
      String sourceType,
      UUID id,
      String code,
      String title,
      String approvalType,
      BigDecimal amount,
      String applicantName,
      OffsetDateTime submittedAt,
      String status,
      String detailPath) {}
}
