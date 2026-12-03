package com.company.ops.api.modules.office.service.approval;

import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.ProcessApprovalRequest;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.office.service.OfficeService;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Office/OA runtime-node approvals. */
@Component
public class OaApprovalHandler implements ApprovalSourceHandler {

  public static final String SOURCE_TYPE = "OA";

  private final OfficeService officeService;

  public OaApprovalHandler(OfficeService officeService) {
    this.officeService = officeService;
  }

  @Override
  public String sourceType() {
    return SOURCE_TYPE;
  }

  @Override
  public boolean canDecide(Authentication authentication) {
    return ApprovalAuthorities.has(authentication, "office:approval:process");
  }

  @Override
  public UnifiedApprovalDecisionResponse decide(UUID id, ApprovalDecisionCommand command) {
    ApprovalResponse response =
        officeService.processApproval(
            id,
            new ProcessApprovalRequest(
                ApprovalStatus.valueOf(command.decision()), command.comment(), command.actorName()));
    return new UnifiedApprovalDecisionResponse(
        SOURCE_TYPE, id, response.status().name(), "审批结论已提交");
  }
}
