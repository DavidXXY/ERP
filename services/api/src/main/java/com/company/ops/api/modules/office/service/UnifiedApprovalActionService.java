package com.company.ops.api.modules.office.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.office.service.approval.ApprovalDecisionCommand;
import com.company.ops.api.modules.office.service.approval.ApprovalSourceHandler;
import com.company.ops.api.modules.office.service.approval.ApprovalStatusNormalizer;
import com.company.ops.api.modules.system.security.UserPrincipal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Single decision entry point for every approval source.
 *
 * <p>Each source registers an {@link ApprovalSourceHandler}; the facade owns decision validation,
 * comment defaults, unknown-source rejection and the response shape, so adding a new approval type
 * no longer means editing a switch statement. Domain state machines remain untouched behind their
 * adapter, which keeps the migration incremental and reversible.
 */
@Service
public class UnifiedApprovalActionService {

  private final Map<String, ApprovalSourceHandler> handlers;

  public UnifiedApprovalActionService(List<ApprovalSourceHandler> handlers) {
    Map<String, ApprovalSourceHandler> byType = new LinkedHashMap<>();
    for (ApprovalSourceHandler handler : handlers) {
      ApprovalSourceHandler previous = byType.put(normalize(handler.sourceType()), handler);
      if (previous != null) {
        throw new IllegalStateException(
            "Duplicate approval source handler: " + handler.sourceType());
      }
    }
    this.handlers = Map.copyOf(byType);
  }

  public Set<String> sourceTypes() {
    return handlers.keySet();
  }

  /** Used by @PreAuthorize; delegates to the adapter that mirrors the original controller. */
  public boolean canDecide(String sourceType) {
    ApprovalSourceHandler handler = handlers.get(normalize(sourceType));
    if (handler == null) {
      return false;
    }
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return handler.canDecide(authentication);
  }

  public UnifiedApprovalDecisionResponse decide(
      String sourceType, UUID id, String decision, String comment) {
    String type = normalize(sourceType);
    ApprovalSourceHandler handler = handlers.get(type);
    if (handler == null) {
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
    UnifiedApprovalDecisionResponse response =
        handler.decide(
            id, new ApprovalDecisionCommand(normalizedDecision, trimmedComment, currentActorName()));
    return new UnifiedApprovalDecisionResponse(
        response.sourceType(),
        response.id(),
        ApprovalStatusNormalizer.canonical(response.status()),
        response.message());
  }

  private static String normalize(String sourceType) {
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
