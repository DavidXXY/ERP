package com.company.ops.api.modules.office.service.approval;

import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import java.util.UUID;
import org.springframework.security.core.Authentication;

/**
 * One approval source behind the unified decision contract.
 *
 * <p>Persistence still belongs to the domain (OA runtime nodes, project status, quote status,
 * contract-change status), but every source must expose the same decision entry point, permission
 * check and response shape. New sources only need to register one bean.
 */
public interface ApprovalSourceHandler {

  /** Stable source type used by the API, for example OA or CONTRACT_CHANGE. */
  String sourceType();

  /** Mirrors the permission of the original controller endpoint. */
  boolean canDecide(Authentication authentication);

  UnifiedApprovalDecisionResponse decide(UUID id, ApprovalDecisionCommand command);
}
