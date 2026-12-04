package com.company.ops.api.modules.crm.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "crm_credit_limit_requests")
public class CreditLimitRequest extends BaseEntity {

  @Column(name = "customer_id", nullable = false)
  private UUID customerId;

  @Column(name = "old_credit_limit", precision = 18, scale = 2)
  private BigDecimal oldCreditLimit;

  @Column(name = "new_credit_limit", nullable = false, precision = 18, scale = 2)
  private BigDecimal newCreditLimit;

  @Column(name = "old_blocked", nullable = false)
  private boolean oldBlocked;

  @Column(name = "new_blocked", nullable = false)
  private boolean newBlocked;

  @Column(length = 500)
  private String reason;

  @Column(nullable = false, length = 24)
  private String status = "PENDING_APPROVAL";

  @Column(length = 80) private String applicant;
  @Column(name = "approved_by", length = 80) private String approvedBy;
  @Column(name = "approved_at") private OffsetDateTime approvedAt;
  @Column(name = "approval_comment", length = 500) private String approvalComment;

  public UUID getCustomerId() { return customerId; }
  public void setCustomerId(UUID value) { customerId = value; }
  public BigDecimal getOldCreditLimit() { return oldCreditLimit; }
  public void setOldCreditLimit(BigDecimal value) { oldCreditLimit = value; }
  public BigDecimal getNewCreditLimit() { return newCreditLimit; }
  public void setNewCreditLimit(BigDecimal value) { newCreditLimit = value; }
  public boolean isOldBlocked() { return oldBlocked; }
  public void setOldBlocked(boolean value) { oldBlocked = value; }
  public boolean isNewBlocked() { return newBlocked; }
  public void setNewBlocked(boolean value) { newBlocked = value; }
  public String getReason() { return reason; }
  public void setReason(String value) { reason = value; }
  public String getStatus() { return status; }
  public void setStatus(String value) { status = value; }
  public String getApplicant() { return applicant; }
  public void setApplicant(String value) { applicant = value; }
  public String getApprovedBy() { return approvedBy; }
  public void setApprovedBy(String value) { approvedBy = value; }
  public OffsetDateTime getApprovedAt() { return approvedAt; }
  public void setApprovedAt(OffsetDateTime value) { approvedAt = value; }
  public String getApprovalComment() { return approvalComment; }
  public void setApprovalComment(String value) { approvalComment = value; }
}
