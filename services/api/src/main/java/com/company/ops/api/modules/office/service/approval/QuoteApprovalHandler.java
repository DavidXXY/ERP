package com.company.ops.api.modules.office.service.approval;

import com.company.ops.api.modules.crm.domain.ApprovalDecision;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ProcessQuoteApprovalRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.QuoteResponse;
import com.company.ops.api.modules.crm.service.CrmOperationsService;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.system.service.ApprovalFlowSecurity;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Quotation approvals currently stored on the quote row. */
@Component
public class QuoteApprovalHandler implements ApprovalSourceHandler {

  public static final String SOURCE_TYPE = "QUOTE";

  private final CrmOperationsService crmOperationsService;
  private final ApprovalFlowSecurity approvalFlowSecurity;

  public QuoteApprovalHandler(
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
    return ApprovalAuthorities.has(authentication, "crm:quote:approve")
        && approvalFlowSecurity.canApprove(SOURCE_TYPE);
  }

  @Override
  public UnifiedApprovalDecisionResponse decide(UUID id, ApprovalDecisionCommand command) {
    QuoteResponse response =
        crmOperationsService.processQuoteApproval(
            id,
            new ProcessQuoteApprovalRequest(
                ApprovalDecision.valueOf(command.decision()),
                command.comment(),
                command.actorName()));
    return new UnifiedApprovalDecisionResponse(
        SOURCE_TYPE, id, response.status().name(), "报价审批结论已提交");
  }
}
