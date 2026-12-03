package com.company.ops.api.modules.office.service.approval;

import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ContractChangeResponse;
import com.company.ops.api.modules.crm.service.CrmOperationsService;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.system.service.ApprovalFlowSecurity;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Contract-change approvals currently stored on the change request row. */
@Component
public class ContractChangeApprovalHandler implements ApprovalSourceHandler {

  public static final String SOURCE_TYPE = "CONTRACT_CHANGE";

  private final CrmOperationsService crmOperationsService;
  private final ApprovalFlowSecurity approvalFlowSecurity;

  public ContractChangeApprovalHandler(
      CrmOperationsService crmOperationsService, ApprovalFlowSecurity approvalFlowSecurity) {
    this.crmOperationsService = crmOperationsService;
    this.approvalFlowSecurity = approvalFlowSecurity;
  }

  @Override
  public String sourceType() {
    return SOURCE_TYPE;
  }

  @Override
  public boolean canDecide(Authentication authentication) {
    return ApprovalAuthorities.has(authentication, "crm:contract:update")
        && approvalFlowSecurity.canApprove(SOURCE_TYPE);
  }

  @Override
  public UnifiedApprovalDecisionResponse decide(UUID id, ApprovalDecisionCommand command) {
    ContractChangeResponse response =
        "APPROVED".equals(command.decision())
            ? crmOperationsService.approveContractChange(
                id, command.actorName(), command.comment())
            : crmOperationsService.rejectContractChange(
                id, command.actorName(), command.comment());
    return new UnifiedApprovalDecisionResponse(
        SOURCE_TYPE, id, response.status(), "合同变更审批结论已提交");
  }
}
