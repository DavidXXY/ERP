package com.company.ops.api.modules.finance.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "fin_budgets", uniqueConstraints = @UniqueConstraint(
    name = "uk_fin_budgets_scope",
    columnNames = {"tenant_id", "fiscal_year", "scope_type", "scope_id", "account_code"}))
public class FinanceBudget extends BaseEntity {

  @Column(name = "fiscal_year", nullable = false)
  private Integer fiscalYear;

  @Column(name = "scope_type", nullable = false, length = 24)
  private String scopeType;

  @Column(name = "scope_id", nullable = false)
  private UUID scopeId;

  @Column(name = "account_code", nullable = false, length = 32)
  private String accountCode;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal amount = BigDecimal.ZERO;

  @Column(name = "used_amount", nullable = false, precision = 18, scale = 2)
  private BigDecimal usedAmount = BigDecimal.ZERO;

  public Integer getFiscalYear() { return fiscalYear; }
  public void setFiscalYear(Integer value) { fiscalYear = value; }
  public String getScopeType() { return scopeType; }
  public void setScopeType(String value) { scopeType = value; }
  public UUID getScopeId() { return scopeId; }
  public void setScopeId(UUID value) { scopeId = value; }
  public String getAccountCode() { return accountCode; }
  public void setAccountCode(String value) { accountCode = value; }
  public BigDecimal getAmount() { return amount; }
  public void setAmount(BigDecimal value) { amount = value; }
  public BigDecimal getUsedAmount() { return usedAmount; }
  public void setUsedAmount(BigDecimal value) { usedAmount = value; }
}
