package com.company.ops.api.modules.inventory.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "inventory_stocktakes")
public class InventoryStocktake extends BaseEntity {

  @Column(nullable = false, length = 64)
  private String code;

  @Column(name = "count_date", nullable = false)
  private LocalDate countDate;

  @Column(nullable = false, length = 24)
  private String status = "DRAFT";

  @Column(length = 500)
  private String remark;

  @Column(name = "counted_by", length = 80) private String countedBy;
  @Column(name = "counted_at") private java.time.OffsetDateTime countedAt;
  @Column(name = "reviewed_by", length = 80) private String reviewedBy;
  @Column(name = "reviewed_at") private java.time.OffsetDateTime reviewedAt;
  @Column(name = "review_comment", length = 500) private String reviewComment;
  @Column(name = "difference_value") private java.math.BigDecimal differenceValue;
  @Column(name = "requires_review", nullable = false) private boolean requiresReview;

  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }
  public LocalDate getCountDate() { return countDate; }
  public void setCountDate(LocalDate countDate) { this.countDate = countDate; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public String getRemark() { return remark; }
  public void setRemark(String remark) { this.remark = remark; }
  public String getCountedBy() { return countedBy; }
  public void setCountedBy(String value) { countedBy = value; }
  public java.time.OffsetDateTime getCountedAt() { return countedAt; }
  public void setCountedAt(java.time.OffsetDateTime value) { countedAt = value; }
  public String getReviewedBy() { return reviewedBy; }
  public void setReviewedBy(String value) { reviewedBy = value; }
  public java.time.OffsetDateTime getReviewedAt() { return reviewedAt; }
  public void setReviewedAt(java.time.OffsetDateTime value) { reviewedAt = value; }
  public String getReviewComment() { return reviewComment; }
  public void setReviewComment(String value) { reviewComment = value; }
  public java.math.BigDecimal getDifferenceValue() { return differenceValue; }
  public void setDifferenceValue(java.math.BigDecimal value) { differenceValue = value; }
  public boolean isRequiresReview() { return requiresReview; }
  public void setRequiresReview(boolean value) { requiresReview = value; }
}
