package com.company.ops.api.modules.office.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.company.ops.api.modules.crm.repository.ContractChangeRequestRepository;
import com.company.ops.api.modules.crm.repository.QuotePlanRepository;
import com.company.ops.api.modules.office.domain.ApprovalRequest;
import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.domain.ApprovalType;
import com.company.ops.api.modules.office.repository.ApprovalRequestRepository;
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
  @Mock private ApprovalLedgerService ledgerService;
  @InjectMocks private UnifiedApprovalService service;

  @Test
  void readsPendingItemsFromUnifiedLedgerAndSortsBySubmittedAtDesc() {
    OffsetDateTime base = OffsetDateTime.parse("2026-12-01T09:00:00+08:00");

    ApprovalRequest oa = item("SP-001", "采购审批", ApprovalType.PURCHASE, null, null,
        new BigDecimal("1000"), "张三", base);
    ApprovalRequest project = item("PRJ-001", "数据中心项目", ApprovalType.PROJECT, "PROJECT",
        java.util.UUID.randomUUID(), new BigDecimal("200000"), "李四", base.plusHours(1));
    ApprovalRequest quote = item("Q-001", "报价审批 Q-001", ApprovalType.QUOTE, "QUOTE",
        java.util.UUID.randomUUID(), new BigDecimal("50000"), "王五", base.plusHours(2));
    ApprovalRequest change = item("C-001", "合同变更审批", ApprovalType.CONTRACT_CHANGE, "CONTRACT_CHANGE",
        java.util.UUID.randomUUID(), BigDecimal.ZERO, "赵六", base.plusHours(3));

    when(approvalRepository.findByStatusOrderByCreatedAtDesc(ApprovalStatus.PENDING))
        .thenReturn(List.of(oa, project, quote, change));

    var items = service.listPending();

    assertThat(items).hasSize(4);
    assertThat(items).extracting(item -> item.sourceType())
        .containsExactly("CONTRACT_CHANGE", "QUOTE", "PROJECT", "OA");
    assertThat(items).extracting(item -> item.status()).containsOnly("PENDING");
  }

  private ApprovalRequest item(String code, String title, ApprovalType type, String sourceType,
      java.util.UUID sourceId, BigDecimal amount, String applicant, OffsetDateTime createdAt) {
    ApprovalRequest request = new ApprovalRequest();
    request.setCode(code);
    request.setTitle(title);
    request.setApprovalType(type);
    request.setSourceType(sourceType);
    request.setSourceId(sourceId);
    request.setAmount(amount);
    request.setApplicantName(applicant);
    request.setStatus(ApprovalStatus.PENDING);
    request.setCreatedAt(createdAt);
    return request;
  }
}
