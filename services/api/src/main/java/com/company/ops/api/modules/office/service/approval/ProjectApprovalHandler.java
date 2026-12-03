package com.company.ops.api.modules.office.service.approval;

import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.project.domain.ProjectApprovalStatus;
import com.company.ops.api.modules.project.dto.ProcessProjectApprovalRequest;
import com.company.ops.api.modules.project.dto.ProjectDetailResponse;
import com.company.ops.api.modules.project.service.ProjectService;
import com.company.ops.api.modules.system.service.ApprovalFlowSecurity;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Project initiation approvals currently stored on the project row. */
@Component
public class ProjectApprovalHandler implements ApprovalSourceHandler {

  public static final String SOURCE_TYPE = "PROJECT";

  private final ProjectService projectService;
  private final ApprovalFlowSecurity approvalFlowSecurity;

  public ProjectApprovalHandler(
      ProjectService projectService, ApprovalFlowSecurity approvalFlowSecurity) {
    this.projectService = projectService;
    this.approvalFlowSecurity = approvalFlowSecurity;
  }

  @Override
  public String sourceType() {
    return SOURCE_TYPE;
  }

  @Override
  public boolean canDecide(Authentication authentication) {
    return ApprovalAuthorities.has(authentication, "project:approve")
        && approvalFlowSecurity.canApprove(SOURCE_TYPE);
  }

  @Override
  public UnifiedApprovalDecisionResponse decide(UUID id, ApprovalDecisionCommand command) {
    ProjectDetailResponse response =
        projectService.processApproval(
            id,
            new ProcessProjectApprovalRequest(
                ProjectApprovalStatus.valueOf(command.decision()), command.comment()));
    return new UnifiedApprovalDecisionResponse(
        SOURCE_TYPE, id, response.project().approvalStatus().name(), "项目审批结论已提交");
  }
}
