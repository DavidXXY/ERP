package com.company.ops.api.modules.office.service;

import com.company.ops.api.modules.crm.domain.ContractChangeRequest;
import com.company.ops.api.modules.crm.domain.QuotePlan;
import com.company.ops.api.modules.crm.domain.QuoteStatus;
import com.company.ops.api.modules.crm.repository.ContractChangeRequestRepository;
import com.company.ops.api.modules.crm.repository.QuotePlanRepository;
import com.company.ops.api.modules.office.domain.ApprovalRequest;
import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDtos.UnifiedApprovalItem;
import com.company.ops.api.modules.office.repository.ApprovalRequestRepository;
import com.company.ops.api.modules.office.service.approval.ApprovalStatusNormalizer;
import com.company.ops.api.modules.project.domain.Project;
import com.company.ops.api.modules.project.domain.ProjectApprovalStatus;
import com.company.ops.api.modules.project.repository.ProjectRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnifiedApprovalService {

  private static final int MAX_ITEMS = 300;

  private final ApprovalRequestRepository approvalRepository;
  private final ProjectRepository projectRepository;
  private final QuotePlanRepository quotePlanRepository;
  private final ContractChangeRequestRepository contractChangeRepository;

  public UnifiedApprovalService(ApprovalRequestRepository approvalRepository,
      ProjectRepository projectRepository, QuotePlanRepository quotePlanRepository,
      ContractChangeRequestRepository contractChangeRepository) {
    this.approvalRepository = approvalRepository;
    this.projectRepository = projectRepository;
    this.quotePlanRepository = quotePlanRepository;
    this.contractChangeRepository = contractChangeRepository;
  }

  @Transactional(readOnly = true)
  public List<UnifiedApprovalItem> listPending() {
    List<UnifiedApprovalItem> items = new ArrayList<>();
    for (ApprovalRequest approval : approvalRepository.findByStatusOrderByCreatedAtDesc(ApprovalStatus.PENDING)) {
      items.add(new UnifiedApprovalItem("OA", approval.getId(), approval.getCode(), approval.getTitle(),
          approval.getApprovalType() == null ? null : approval.getApprovalType().name(),
          approval.getAmount(), approval.getApplicantName(), approval.getCreatedAt(),
          ApprovalStatusNormalizer.canonical(approval.getStatus().name()), "/office/approvals/" + approval.getId()));
    }
    for (Project project : projectRepository.findByApprovalStatus(ProjectApprovalStatus.PENDING)) {
      items.add(new UnifiedApprovalItem("PROJECT", project.getId(), project.getCode(), project.getName(),
          "PROJECT", project.getContractAmount(), project.getManagerName(), project.getCreatedAt(),
          ApprovalStatusNormalizer.canonical(project.getApprovalStatus().name()), "/projects/" + project.getId()));
    }
    for (QuotePlan quote : quotePlanRepository.findByStatusOrderByUpdatedAtDesc(QuoteStatus.PENDING_APPROVAL)) {
      items.add(new UnifiedApprovalItem("QUOTE", quote.getId(), quote.getCode(), "报价审批 " + quote.getCode(),
          "QUOTE", quote.getAmount(), quote.getCreatedBy(), quote.getUpdatedAt(),
          ApprovalStatusNormalizer.canonical(quote.getStatus().name()), "/crm/quotes/" + quote.getId()));
    }
    for (ContractChangeRequest change : contractChangeRepository.findByStatusOrderByRequestedAtDesc("PENDING")) {
      items.add(new UnifiedApprovalItem("CONTRACT_CHANGE", change.getId(), change.getContractId().toString(),
          "合同变更审批", "CONTRACT_CHANGE", BigDecimal.ZERO, change.getRequestedBy(),
          change.getRequestedAt(), ApprovalStatusNormalizer.canonical(change.getStatus()), "/crm/contracts/" + change.getContractId()));
    }
    items.sort(Comparator.comparing(UnifiedApprovalItem::submittedAt,
        Comparator.nullsLast(Comparator.reverseOrder())));
    return items.size() > MAX_ITEMS ? items.subList(0, MAX_ITEMS) : items;
  }
}
