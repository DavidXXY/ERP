package com.company.ops.api.modules.office.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.crm.domain.ApprovalDecision;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ApprovalActionRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ContractChangeResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ProcessQuoteApprovalRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.QuoteResponse;
import com.company.ops.api.modules.crm.service.CrmOperationsService;
import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.ProcessApprovalRequest;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.project.domain.ProjectApprovalStatus;
import com.company.ops.api.modules.project.dto.ProcessProjectApprovalRequest;
import com.company.ops.api.modules.project.dto.ProjectDetailResponse;
import com.company.ops.api.modules.project.service.ProjectService;
import com.company.ops.api.modules.system.security.UserPrincipal;
import com.company.ops.api.modules.system.service.ApprovalFlowSecurity;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Single entry point for approval decisions across the five existing state machines.
 *
 * <p>The domain services keep their own status fields for compatibility, but every decision now flows
 * through this facade so permission checks, operator identity, audit comments and API shape stay
 * consistent. A future migration can replace the adapters with one runtime engine without changing
 * the controller contract.
 */
@Service
public class UnifiedApprovalActionService {

  private static final Set<String> SOURCE_TYPES =
      Set.of("OA", "PROJECT", "QUOTE", "CONTRACT_CHANGE");

  private final OfficeService officeService;
  private final ProjectService projectService;
  private final CrmOperationsService crmOperationsService;
  private final ApprovalFlowSecurity approvalFlowSecurity;

  public UnifiedApprovalActionService(
      OfficeService officeService,
      ProjectService projectService,
      CrmOperationsService crmOperationsService,
      ApprovalFlowSecurity approvalFlowSecurity) {
    this.officeService = officeService;
    this.projectService = projectService;
    this.crmOperationsService = crmOperationsService;
    this.approvalFlowSecurity = approvalFlowSecurity;
  }

  /** Used by @PreAuthorize; mirrors the permission each original controller required. */
  public boolean canDecide(String sourceType) {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || authentication.getPrincipal() == null) return false;
    return switch (normalize(sourceType)) {
      case "OA" -> hasAuthority(authentication, "office:approval:process");
      case "PROJECT" ->
          hasAuthority(authentication, "project:approve")
              && approvalFlowSecurity.canApprove("PROJECT");
      case "QUOTE" ->
          hasAuthority(authentication, "crm:quote:approve")
              && approvalFlowSecurity.canApprove("QUOTE");
      case "CONTRACT_CHANGE" ->
          hasAuthority(authentication, "crm:contract:update")
              && approvalFlowSecurity.canApprove("CONTRACT_CHANGE");
      default -> false;
    };
  }

  public UnifiedApprovalDecisionResponse decide(
      String sourceType, UUID id, String decision, String comment) {
    String type = normalize(sourceType);
    if (!SOURCE_TYPES.contains(type)) {
      throw new BusinessException("不支持的审批来源：" + sourceType);
    }
    String normalizedDecision = decision == null ? "" : decision.trim().toUpperCase(Locale.ROOT);
    if (!"APPROVED".equals(normalizedDecision) && !"REJECTED".equals(normalizedDecision)) {
      throw new BusinessException("审批结论只能为 APPROVED 或 REJECTED");
    }
    String trimmedComment = comment == null ? "" : comment.trim();
    if (trimmedComment.isBlank()) {
      trimmedComment = "APPROVED".equals(normalizedDecision) ? "同意" : "驳回";
    }
    String actorName = currentActorName();
    return switch (type) {
      case "OA" -> decideOffice(id, normalizedDecision, trimmedComment, actorName);
      case "PROJECT" -> decideProject(id, normalizedDecision, trimmedComment);
      case "QUOTE" -> decideQuote(id, normalizedDecision, trimmedComment, actorName);
      case "CONTRACT_CHANGE" ->
          decideContractChange(id, normalizedDecision, trimmedComment, actorName);
      default -> throw new BusinessException("不支持的审批来源：" + sourceType);
    };
  }

  private UnifiedApprovalDecisionResponse decideOffice(
      UUID id, String decision, String comment, String actorName) {
    ApprovalResponse response =
        officeService.processApproval(
            id,
            new ProcessApprovalRequest(
                ApprovalStatus.valueOf(decision), comment, actorName));
    return new UnifiedApprovalDecisionResponse(
        "OA", id, response.status().name(), "审批结论已提交");
  }

  private UnifiedApprovalDecisionResponse decideProject(
      UUID id, String decision, String comment) {
    ProjectDetailResponse response =
        projectService.processApproval(
            id, new ProcessProjectApprovalRequest(ProjectApprovalStatus.valueOf(decision), comment));
    return new UnifiedApprovalDecisionResponse(
        "PROJECT", id, response.project().approvalStatus().name(), "项目审批结论已提交");
  }

  private UnifiedApprovalDecisionResponse decideQuote(
      UUID id, String decision, String comment, String actorName) {
    QuoteResponse response =
        crmOperationsService.processQuoteApproval(
            id,
            new ProcessQuoteApprovalRequest(
                ApprovalDecision.valueOf(decision), comment, actorName));
    return new UnifiedApprovalDecisionResponse(
        "QUOTE", id, response.status().name(), "报价审批结论已提交");
  }

  private UnifiedApprovalDecisionResponse decideContractChange(
      UUID id, String decision, String comment, String actorName) {
    ContractChangeResponse response =
        "APPROVED".equals(decision)
            ? crmOperationsService.approveContractChange(id, actorName, comment)
            : crmOperationsService.rejectContractChange(id, actorName, comment);
    return new UnifiedApprovalDecisionResponse(
        "CONTRACT_CHANGE", id, response.status(), "合同变更审批结论已提交");
  }

  private boolean hasAuthority(Authentication authentication, String authority) {
    return authentication.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .anyMatch(authority::equals);
  }

  private String normalize(String sourceType) {
    return sourceType == null ? "" : sourceType.trim().toUpperCase(Locale.ROOT).replace('-', '_');
  }

  private String currentActorName() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
      return principal.displayName();
    }
    return "系统";
  }
}
