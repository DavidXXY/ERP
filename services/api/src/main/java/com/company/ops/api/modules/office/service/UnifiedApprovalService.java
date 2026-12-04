package com.company.ops.api.modules.office.service;

import com.company.ops.api.modules.crm.domain.ContractChangeRequest;
import com.company.ops.api.modules.crm.domain.QuotePlan;
import com.company.ops.api.modules.crm.domain.QuoteStatus;
import com.company.ops.api.modules.crm.repository.ContractChangeRequestRepository;
import com.company.ops.api.modules.crm.repository.QuotePlanRepository;
import com.company.ops.api.modules.office.domain.ApprovalRequest;
import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.domain.ApprovalType;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDtos.UnifiedApprovalItem;
import com.company.ops.api.modules.office.repository.ApprovalRequestRepository;
import com.company.ops.api.modules.office.service.approval.ApprovalStatusNormalizer;
import com.company.ops.api.modules.project.domain.Project;
import com.company.ops.api.modules.project.domain.ProjectApprovalStatus;
import com.company.ops.api.modules.project.repository.ProjectRepository;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 统一待办只读 oa_approval_requests 一张表。项目/报价/合同变更的旧记录在首次读取时幂等补录到台账，
 * 之后所有来源都走同一张表，不再在内存里做四路 union。
 */
@Service
public class UnifiedApprovalService {

  private static final int MAX_ITEMS = 300;

  private final ApprovalRequestRepository approvalRepository;
  private final ProjectRepository projectRepository;
  private final QuotePlanRepository quotePlanRepository;
  private final ContractChangeRequestRepository contractChangeRepository;
  private final ApprovalLedgerService ledgerService;

  public UnifiedApprovalService(ApprovalRequestRepository approvalRepository,
      ProjectRepository projectRepository, QuotePlanRepository quotePlanRepository,
      ContractChangeRequestRepository contractChangeRepository, ApprovalLedgerService ledgerService) {
    this.approvalRepository = approvalRepository;
    this.projectRepository = projectRepository;
    this.quotePlanRepository = quotePlanRepository;
    this.contractChangeRepository = contractChangeRepository;
    this.ledgerService = ledgerService;
  }

  @Transactional
  public List<UnifiedApprovalItem> listPending() {
    syncLegacyPending();
    List<UnifiedApprovalItem> items = approvalRepository
        .findByStatusOrderByCreatedAtDesc(ApprovalStatus.PENDING).stream()
        .map(this::toItem)
        .sorted(Comparator.comparing(UnifiedApprovalItem::submittedAt,
            Comparator.nullsLast(Comparator.reverseOrder())))
        .toList();
    return items.size() > MAX_ITEMS ? items.subList(0, MAX_ITEMS) : items;
  }

  private void syncLegacyPending() {
    for (Project project : projectRepository.findByApprovalStatus(ProjectApprovalStatus.PENDING)) {
      ledgerService.submit("PROJECT", project.getId(), ApprovalType.PROJECT, project.getCode(),
          project.getName(), project.getCode(), project.getContractAmount(), project.getManagerName(),
          "项目立项审批");
    }
    for (QuotePlan quote : quotePlanRepository.findByStatusOrderByUpdatedAtDesc(QuoteStatus.PENDING_APPROVAL)) {
      ledgerService.submit("QUOTE", quote.getId(), ApprovalType.QUOTE, quote.getCode(),
          "报价审批 " + quote.getCode(), quote.getCode(), quote.getAmount(), quote.getCreatedBy(),
          "报价审批");
    }
    for (ContractChangeRequest change : contractChangeRepository.findByStatusOrderByRequestedAtDesc("PENDING")) {
      ledgerService.submit("CONTRACT_CHANGE", change.getId(), ApprovalType.CONTRACT_CHANGE,
          "CHG-" + change.getId(), "合同变更审批", change.getContractId().toString(),
          BigDecimal.ZERO, change.getRequestedBy(), change.getReason());
    }
  }

  private UnifiedApprovalItem toItem(ApprovalRequest approval) {
    String sourceType = approval.getSourceType();
    if (sourceType == null) {
      ApprovalType type = approval.getApprovalType();
      sourceType = type == ApprovalType.PROJECT || type == ApprovalType.QUOTE
          || type == ApprovalType.CONTRACT_CHANGE ? type.name() : "OA";
    }
    String detailPath = switch (sourceType) {
      case "PROJECT" -> "/projects/" + approval.getSourceId();
      case "QUOTE" -> "/crm/quotes/" + approval.getSourceId();
      case "CONTRACT_CHANGE" -> "/crm/contracts/" + approval.getSourceNo();
      default -> "/office/approvals/" + approval.getId();
    };
    return new UnifiedApprovalItem(sourceType, approval.getId(), approval.getCode(), approval.getTitle(),
        approval.getApprovalType() == null ? null : approval.getApprovalType().name(), approval.getAmount(),
        approval.getApplicantName(), approval.getCreatedAt(),
        ApprovalStatusNormalizer.canonical(approval.getStatus() == null ? null : approval.getStatus().name()),
        detailPath);
  }
}
