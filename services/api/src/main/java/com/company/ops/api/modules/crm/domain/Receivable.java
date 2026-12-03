package com.company.ops.api.modules.crm.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnDefault;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "fin_receivables")
public class Receivable extends BaseEntity {

  @Column(name = "customer_id", nullable = false)
  private UUID customerId;

  @Column(name = "contract_id")
  private UUID contractId;

  @Column(name = "organization_id")
  private UUID organizationId;

  @Column(name = "sales_owner_user_id")
  private UUID salesOwnerUserId;

  @Column(nullable = false, length = 64)
  private String code;

  @Column(name = "source_no", nullable = false, length = 64)
  private String sourceNo;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal amount;

  @Column(name = "due_date", nullable = false)
  private LocalDate dueDate;

  @Column(name = "invoice_no", length = 80)
  private String invoiceNo;

  @Column(name = "invoice_date")
  private LocalDate invoiceDate;

  @Column(name = "tax_status", nullable = false, length = 24)
  private String taxStatus = "NORMAL";

  @Column(name = "tax_adjustment_reason", length = 500)
  private String taxAdjustmentReason;

  @Column(name = "tax_adjusted_at")
  private OffsetDateTime taxAdjustedAt;

  @Column(name = "tax_adjusted_by", length = 80)
  private String taxAdjustedBy;

  @Column(name = "invoice_requested", nullable = false)
  private boolean invoiceRequested = false;

  @Column(name = "invoice_requested_by", length = 80)
  private String invoiceRequestedBy;

  @Column(name = "invoice_requested_at")
  private OffsetDateTime invoiceRequestedAt;

  @Column(name = "invoice_request_remark", length = 500)
  private String invoiceRequestRemark;

  @Enumerated(EnumType.STRING)
  @Column(name = "invoice_request_status", nullable = false, length = 32)
  private InvoiceRequestStatus invoiceRequestStatus = InvoiceRequestStatus.NOT_REQUESTED;

  @Column(name = "invoice_reviewed_by", length = 80)
  private String invoiceReviewedBy;

  @Column(name = "invoice_reviewed_at")
  private OffsetDateTime invoiceReviewedAt;

  @Column(name = "invoice_review_comment", length = 500)
  private String invoiceReviewComment;

  @Column(name = "settled_amount", nullable = false, precision = 14, scale = 2)
  private BigDecimal settledAmount = BigDecimal.ZERO;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private ReceivableStatus status = ReceivableStatus.INVOICE_PENDING;

  /** 收入是否已在业务发生时确认；为 true 时开票只登记票据，不再重复过收入凭证。 */
  @Column(name = "revenue_recognized", nullable = false)
  @ColumnDefault("false")
  private boolean revenueRecognized = false;

  public boolean isRevenueRecognized() {
    return revenueRecognized;
  }

  public void setRevenueRecognized(boolean revenueRecognized) {
    this.revenueRecognized = revenueRecognized;
  }

  public UUID getCustomerId() {
    return customerId;
  }

  public void setCustomerId(UUID customerId) {
    this.customerId = customerId;
  }

  public UUID getContractId() {
    return contractId;
  }

  public void setContractId(UUID contractId) {
    this.contractId = contractId;
  }

  public UUID getOrganizationId() {
    return organizationId;
  }

  public void setOrganizationId(UUID organizationId) {
    this.organizationId = organizationId;
  }

  public UUID getSalesOwnerUserId() {
    return salesOwnerUserId;
  }

  public void setSalesOwnerUserId(UUID salesOwnerUserId) {
    this.salesOwnerUserId = salesOwnerUserId;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getSourceNo() {
    return sourceNo;
  }

  public void setSourceNo(String sourceNo) {
    this.sourceNo = sourceNo;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public LocalDate getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDate dueDate) {
    this.dueDate = dueDate;
  }

  public ReceivableStatus getStatus() {
    return status;
  }

  public void setStatus(ReceivableStatus status) {
    this.status = status;
  }

  public String getInvoiceNo() {
    return invoiceNo;
  }

  public void setInvoiceNo(String invoiceNo) {
    this.invoiceNo = invoiceNo;
  }

  public LocalDate getInvoiceDate() {
    return invoiceDate;
  }

  public void setInvoiceDate(LocalDate invoiceDate) {
    this.invoiceDate = invoiceDate;
  }

  public String getTaxStatus() { return taxStatus; }
  public void setTaxStatus(String value) { taxStatus = value; }
  public String getTaxAdjustmentReason() { return taxAdjustmentReason; }
  public void setTaxAdjustmentReason(String value) { taxAdjustmentReason = value; }
  public OffsetDateTime getTaxAdjustedAt() { return taxAdjustedAt; }
  public void setTaxAdjustedAt(OffsetDateTime value) { taxAdjustedAt = value; }
  public String getTaxAdjustedBy() { return taxAdjustedBy; }
  public void setTaxAdjustedBy(String value) { taxAdjustedBy = value; }

  public boolean isInvoiceRequested() {
    return invoiceRequested;
  }

  public void setInvoiceRequested(boolean invoiceRequested) {
    this.invoiceRequested = invoiceRequested;
  }

  public String getInvoiceRequestedBy() {
    return invoiceRequestedBy;
  }

  public void setInvoiceRequestedBy(String invoiceRequestedBy) {
    this.invoiceRequestedBy = invoiceRequestedBy;
  }

  public OffsetDateTime getInvoiceRequestedAt() {
    return invoiceRequestedAt;
  }

  public void setInvoiceRequestedAt(OffsetDateTime invoiceRequestedAt) {
    this.invoiceRequestedAt = invoiceRequestedAt;
  }

  public String getInvoiceRequestRemark() {
    return invoiceRequestRemark;
  }

  public void setInvoiceRequestRemark(String invoiceRequestRemark) {
    this.invoiceRequestRemark = invoiceRequestRemark;
  }

  public InvoiceRequestStatus getInvoiceRequestStatus() { return invoiceRequestStatus; }
  public void setInvoiceRequestStatus(InvoiceRequestStatus status) { this.invoiceRequestStatus = status; }
  public String getInvoiceReviewedBy() { return invoiceReviewedBy; }
  public void setInvoiceReviewedBy(String value) { this.invoiceReviewedBy = value; }
  public OffsetDateTime getInvoiceReviewedAt() { return invoiceReviewedAt; }
  public void setInvoiceReviewedAt(OffsetDateTime value) { this.invoiceReviewedAt = value; }
  public String getInvoiceReviewComment() { return invoiceReviewComment; }
  public void setInvoiceReviewComment(String value) { this.invoiceReviewComment = value; }

  public BigDecimal getSettledAmount() {
    return settledAmount;
  }

  public void setSettledAmount(BigDecimal settledAmount) {
    this.settledAmount = settledAmount;
  }
}
