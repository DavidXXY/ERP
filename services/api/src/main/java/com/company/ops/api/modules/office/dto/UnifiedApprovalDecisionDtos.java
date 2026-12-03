package com.company.ops.api.modules.office.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class UnifiedApprovalDecisionDtos {

  private UnifiedApprovalDecisionDtos() {}

  public record UnifiedApprovalDecisionRequest(
      @NotBlank @Size(max = 20) String decision,
      @Size(max = 500) String comment) {}

  public record UnifiedApprovalDecisionResponse(
      String sourceType, UUID id, String status, String message) {}
}
