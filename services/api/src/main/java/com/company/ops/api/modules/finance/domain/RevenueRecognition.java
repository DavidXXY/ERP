package com.company.ops.api.modules.finance.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "fin_revenue_recognitions")
public class RevenueRecognition extends BaseEntity {

  public static final String SOURCE_SALES_SHIPMENT = "SALES_SHIPMENT";
  public static final String SOURCE_SALES_RETURN = "SALES_RETURN";
  public static final String SOURCE_CONTRACT_MILESTONE = "CONTRACT_MILESTONE";

  @Column(name = "contract_id")
  private UUID contractId;

  @Column(name = "milestone_id")
  private UUID milestoneId;

  @Column(nullable = false, length = 64)
  private String code;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal amount;

  @Column(name = "recognize_date", nullable = false)
  private LocalDate recognizeDate;

  @Column(name = "recognized_by", length = 80)
  private String recognizedBy;

  @Column(length = 500)
  private String remark;

  @Column(name = "source_type", length = 32)
  private String sourceType;

  @Column(name = "source_id")
  private UUID sourceId;

  @Column(name = "source_no", length = 64)
  private String sourceNo;

  @Column(name = "gross_amount", precision = 14, scale = 2)
  private BigDecimal grossAmount;

  @Column(name = "tax_amount", precision = 14, scale = 2)
  private BigDecimal taxAmount = BigDecimal.ZERO;

  @Column(name = "tax_rate", precision = 5, scale = 2)
  private BigDecimal taxRate;

  public UUID getContractId() { return contractId; }
  public void setContractId(UUID contractId) { this.contractId = contractId; }
  public UUID getMilestoneId() { return milestoneId; }
  public void setMilestoneId(UUID milestoneId) { this.milestoneId = milestoneId; }
  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }
  public BigDecimal getAmount() { return amount; }
  public void setAmount(BigDecimal amount) { this.amount = amount; }
  public LocalDate getRecognizeDate() { return recognizeDate; }
  public void setRecognizeDate(LocalDate recognizeDate) { this.recognizeDate = recognizeDate; }
  public String getRecognizedBy() { return recognizedBy; }
  public void setRecognizedBy(String recognizedBy) { this.recognizedBy = recognizedBy; }
  public String getRemark() { return remark; }
  public void setRemark(String remark) { this.remark = remark; }
  public String getSourceType() { return sourceType; }
  public void setSourceType(String sourceType) { this.sourceType = sourceType; }
  public UUID getSourceId() { return sourceId; }
  public void setSourceId(UUID sourceId) { this.sourceId = sourceId; }
  public String getSourceNo() { return sourceNo; }
  public void setSourceNo(String sourceNo) { this.sourceNo = sourceNo; }
  public BigDecimal getGrossAmount() { return grossAmount; }
  public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }
  public BigDecimal getTaxAmount() { return taxAmount; }
  public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }
  public BigDecimal getTaxRate() { return taxRate; }
  public void setTaxRate(BigDecimal taxRate) { this.taxRate = taxRate; }
}
