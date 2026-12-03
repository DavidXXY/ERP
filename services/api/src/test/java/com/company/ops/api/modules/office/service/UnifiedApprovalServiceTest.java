package com.company.ops.api.modules.office.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.company.ops.api.modules.crm.domain.ContractChangeRequest;
import com.company.ops.api.modules.crm.domain.QuotePlan;
import com.company.ops.api.modules.crm.domain.QuoteStatus;
import com.company.ops.api.modules.crm.repository.ContractChangeRequestRepository;
import com.company.ops.api.modules.crm.repository.QuotePlanRepository;
import com.company.ops.api.modules.office.domain.ApprovalRequest;
import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.domain.ApprovalType;
import com.company.ops.api.modules.office.repository.ApprovalRequestRepository;
import com.company.ops.api.modules.project.domain.Project;
import com.company.ops.api.modules.project.domain.ProjectApprovalStatus;
import com.company.ops.api.modules.project.repository.ProjectRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UnifiedApprovalServiceTest {

  @Mock private ApprovalRequestRepository approvalRepository;
  @Mock private ProjectRepository projectRepository;
  @Mock private QuotePlanRepository quotePlanRepository;
  @Mock private ContractChangeRequestRepository contractChangeRepository;
  @InjectMocks private UnifiedApprovalService service;

  @Test
  void mergesFourApprovalSourcesAndSortsBySubmittedAtDesc() {
    OffsetDateTime base = OffsetDateTime.parse("2026-12-01T09:00:00+08:00");

    ApprovalRequest oa = new ApprovalRequest();
    oa.setCode("SP-001");
    oa.setTitle("采购审批");
    oa.setApprovalType(ApprovalType.PURCHASE);
    oa.setAmount(new BigDecimal("1000"));
    oa.setApplicantName("张三");
    oa.setStatus(ApprovalStatus.PENDING);
    oa.setCreatedAt(base);

    Project project = new Project();
    project.setCode("PRJ-001");
    project.setName("数据中心项目");
    project.setContractAmount(new BigDecimal("200000"));
    project.setManagerName("李四");
    project.setApprovalStatus(ProjectApprovalStatus.PENDING);
    project.setCreatedAt(base.plusHours(1));

    QuotePlan quote = new QuotePlan();
    quote.setCode("Q-001");
    quote.setAmount(new BigDecimal("50000"));
    quote.setCreatedBy("王五");
    quote.setStatus(QuoteStatus.PENDING_APPROVAL);
    quote.setUpdatedAt(base.plusHours(2));

    ContractChangeRequest change = new ContractChangeRequest();
    change.setContractId(java.util.UUID.randomUUID());
    change.setRequestedBy("赵六");
    change.setRequestedAt(base.plusHours(3));
    change.setStatus("PENDING");

    when(approvalRepository.findByStatusOrderByCreatedAtDesc(ApprovalStatus.PENDING)).thenReturn(List.of(oa));
    when(projectRepository.findByApprovalStatus(ProjectApprovalStatus.PENDING)).thenReturn(List.of(project));
    when(quotePlanRepository.findByStatusOrderByUpdatedAtDesc(QuoteStatus.PENDING_APPROVAL)).thenReturn(List.of(quote));
    when(contractChangeRepository.findByStatusOrderByRequestedAtDesc("PENDING")).thenReturn(List.of(change));

    var items = service.listPending();

    assertThat(items).hasSize(4);
    assertThat(items).extracting(item -> item.sourceType())
        .containsExactly("CONTRACT_CHANGE", "QUOTE", "PROJECT", "OA");
    assertThat(items).extracting(item -> item.status())
        .containsOnly("PENDING");
  }
}
