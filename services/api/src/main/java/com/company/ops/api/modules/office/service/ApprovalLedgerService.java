package com.company.ops.api.modules.office.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.office.domain.ApprovalRequest;
import com.company.ops.api.modules.office.domain.ApprovalStatus;
import com.company.ops.api.modules.office.domain.ApprovalType;
import com.company.ops.api.modules.office.repository.ApprovalRequestRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 统一审批台账：所有来源的审批实例都落到 oa_approval_requests。 */
@Service
public class ApprovalLedgerService {

  private final ApprovalRequestRepository repository;

  public ApprovalLedgerService(ApprovalRequestRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public ApprovalRequest submit(
      String sourceType,
      UUID sourceId,
      ApprovalType type,
      String code,
      String title,
      String sourceNo,
      BigDecimal amount,
      String applicantName,
      String content
  ) {
    ApprovalRequest request = repository.findBySourceTypeAndSourceId(sourceType, sourceId)
        .orElseGet(ApprovalRequest::new);
    if (request.getId() == null) {
      request.setCode(code);
      request.setSourceType(sourceType);
      request.setSourceId(sourceId);
      request.setApplicantName(applicantName);
    }
    request.setApprovalType(type);
    request.setTitle(title);
    request.setSourceNo(sourceNo);
    request.setAmount(amount);
    request.setContent(content);
    request.setStatus(ApprovalStatus.PENDING);
    request.setApproverName(null);
    request.setApprovalComment(null);
    request.setProcessedAt(null);
    return repository.save(request);
  }

  @Transactional
  public Optional<ApprovalRequest> complete(
      String sourceType, UUID sourceId, ApprovalStatus status, String approverName, String comment
  ) {
    Optional<ApprovalRequest> found = repository.findBySourceTypeAndSourceId(sourceType, sourceId);
    found.ifPresent(request -> {
      request.setStatus(status);
      request.setApproverName(approverName);
      request.setApprovalComment(comment);
      request.setProcessedAt(OffsetDateTime.now());
      repository.save(request);
    });
    return found;
  }

  @Transactional
  public void requirePending(String sourceType, UUID sourceId) {
    repository.findBySourceTypeAndSourceId(sourceType, sourceId)
        .filter(item -> item.getStatus() == ApprovalStatus.PENDING)
        .orElseThrow(() -> new BusinessException("该审批已处理"));
  }
}
