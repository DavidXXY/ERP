package com.company.ops.api.modules.office.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ContractChangeResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.QuoteResponse;
import com.company.ops.api.modules.crm.service.CrmOperationsService;
import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalResponse;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.office.service.approval.ContractChangeApprovalHandler;
import com.company.ops.api.modules.office.service.approval.OaApprovalHandler;
import com.company.ops.api.modules.office.service.approval.ProjectApprovalHandler;
import com.company.ops.api.modules.office.service.approval.QuoteApprovalHandler;
import com.company.ops.api.modules.project.domain.ProjectApprovalStatus;
import com.company.ops.api.modules.project.dto.ProjectDetailResponse;
import com.company.ops.api.modules.project.dto.ProjectResponse;
import com.company.ops.api.modules.project.service.ProjectService;
import com.company.ops.api.modules.system.service.ApprovalFlowSecurity;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class UnifiedApprovalActionServiceTest {

  private final OfficeService officeService = mock(OfficeService.class);
  private final ProjectService projectService = mock(ProjectService.class);
  private final CrmOperationsService crmOperationsService = mock(CrmOperationsService.class);
  private final ApprovalFlowSecurity approvalFlowSecurity = mock(ApprovalFlowSecurity.class);
  private final UnifiedApprovalActionService service =
      new UnifiedApprovalActionService(
          List.of(
              new OaApprovalHandler(officeService),
              new ProjectApprovalHandler(projectService, approvalFlowSecurity),
              new QuoteApprovalHandler(crmOperationsService, approvalFlowSecurity),
              new ContractChangeApprovalHandler(crmOperationsService, approvalFlowSecurity)));

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void dispatchesOfficeDecision() {
    UUID id = UUID.randomUUID();
    ApprovalResponse response = mock(ApprovalResponse.class);
    when(response.status()).thenReturn(ApprovalStatus.APPROVED);
    when(officeService.processApproval(eq(id), any())).thenReturn(response);

    UnifiedApprovalDecisionResponse result = service.decide("OA", id, "APPROVED", "");

    assertEquals("OA", result.sourceType());
    assertEquals("APPROVED", result.status());
    verify(officeService).processApproval(eq(id), any());
  }

  @Test
  void dispatchesProjectDecision() {
    UUID id = UUID.randomUUID();
    ProjectDetailResponse detail = mock(ProjectDetailResponse.class);
    ProjectResponse project = mock(ProjectResponse.class);
    when(project.approvalStatus()).thenReturn(ProjectApprovalStatus.APPROVED);
    when(detail.project()).thenReturn(project);
    when(projectService.processApproval(eq(id), any())).thenReturn(detail);

    UnifiedApprovalDecisionResponse result = service.decide("PROJECT", id, "APPROVED", "ok");

    assertEquals("APPROVED", result.status());
  }

  @Test
  void dispatchesQuoteDecision() {
    UUID id = UUID.randomUUID();
    QuoteResponse response = mock(QuoteResponse.class);
    when(response.status()).thenReturn(com.company.ops.api.modules.crm.domain.QuoteStatus.APPROVED);
    when(crmOperationsService.processQuoteApproval(eq(id), any())).thenReturn(response);

    UnifiedApprovalDecisionResponse result = service.decide("QUOTE", id, "APPROVED", "ok");

    assertEquals("APPROVED", result.status());
  }

  @Test
  void dispatchesContractChangeRejection() {
    UUID id = UUID.randomUUID();
    ContractChangeResponse response = mock(ContractChangeResponse.class);
    when(response.status()).thenReturn("REJECTED");
    when(crmOperationsService.rejectContractChange(eq(id), any(), any())).thenReturn(response);

    UnifiedApprovalDecisionResponse result = service.decide("CONTRACT_CHANGE", id, "REJECTED", "");

    assertEquals("REJECTED", result.status());
  }

  @Test
  void rejectsInvalidDecisionAndSource() {
    assertThrows(
        BusinessException.class, () -> service.decide("OA", UUID.randomUUID(), "MAYBE", ""));
    assertThrows(
        BusinessException.class,
        () -> service.decide("UNKNOWN", UUID.randomUUID(), "APPROVED", ""));
  }

  @Test
  void normalizesSourceType() {
    UUID id = UUID.randomUUID();
    ApprovalResponse response = mock(ApprovalResponse.class);
    when(response.status()).thenReturn(ApprovalStatus.APPROVED);
    when(officeService.processApproval(eq(id), any())).thenReturn(response);

    assertEquals("APPROVED", service.decide("oa", id, "approved", "").status());
    assertTrue(service.sourceTypes().contains("CONTRACT_CHANGE"));
  }

  @Test
  void permissionCheckMirrorsOriginalControllers() {
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                "tester",
                null,
                java.util.List.of(new SimpleGrantedAuthority("project:approve"))));
    when(approvalFlowSecurity.canApprove("PROJECT")).thenReturn(true);
    assertTrue(service.canDecide("PROJECT"));
    assertFalse(service.canDecide("OA"));
    assertFalse(service.canDecide("UNKNOWN"));
  }
}
