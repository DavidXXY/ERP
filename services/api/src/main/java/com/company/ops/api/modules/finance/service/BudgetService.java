package com.company.ops.api.modules.finance.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.finance.domain.FinanceBudget;
import com.company.ops.api.modules.finance.dto.BudgetDtos.BudgetCheckResponse;
import com.company.ops.api.modules.finance.dto.BudgetDtos.BudgetResponse;
import com.company.ops.api.modules.finance.dto.BudgetDtos.SaveBudgetRequest;
import com.company.ops.api.modules.finance.repository.FinanceBudgetRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 统一预算控制：按年度 + 范围 + 科目占用预算。
 * 未配置预算的范围不拦截（保持向后兼容），一旦配置则严格校验。
 */
@Service
public class BudgetService {

  public static final String SCOPE_COMPANY = "COMPANY";
  public static final String SCOPE_DEPARTMENT = "DEPARTMENT";
  public static final String SCOPE_PROJECT = "PROJECT";
  public static final UUID COMPANY_SCOPE_ID = new UUID(0L, 0L);

  private final FinanceBudgetRepository budgetRepository;

  public BudgetService(FinanceBudgetRepository budgetRepository) {
    this.budgetRepository = budgetRepository;
  }

  @Transactional(readOnly = true)
  public List<BudgetResponse> list(Integer fiscalYear) {
    int year = fiscalYear == null ? LocalDate.now().getYear() : fiscalYear;
    return budgetRepository.findAllByFiscalYearOrderByScopeTypeAscScopeIdAscAccountCodeAsc(year)
        .stream().map(this::toResponse).toList();
  }

  @Transactional
  public BudgetResponse save(SaveBudgetRequest request) {
    String scopeType = normalizeScopeType(request.scopeType());
    UUID scopeId = request.scopeId() == null ? COMPANY_SCOPE_ID : request.scopeId();
    FinanceBudget budget = budgetRepository
        .findByFiscalYearAndScopeTypeAndScopeIdAndAccountCode(
            request.fiscalYear(), scopeType, scopeId, request.accountCode().trim())
        .orElseGet(FinanceBudget::new);
    budget.setFiscalYear(request.fiscalYear());
    budget.setScopeType(scopeType);
    budget.setScopeId(scopeId);
    budget.setAccountCode(request.accountCode().trim());
    BigDecimal used = budget.getUsedAmount() == null ? BigDecimal.ZERO : budget.getUsedAmount();
    if (request.amount().compareTo(used) < 0) {
      throw new BusinessException("预算金额不能低于已占用金额 "
          + used.stripTrailingZeros().toPlainString());
    }
    budget.setAmount(request.amount());
    if (budget.getUsedAmount() == null) {
      budget.setUsedAmount(BigDecimal.ZERO);
    }
    return toResponse(budgetRepository.save(budget));
  }

  @Transactional(readOnly = true)
  public BudgetCheckResponse preview(LocalDate date, String scopeType, UUID scopeId,
      String accountCode, BigDecimal amount) {
    FinanceBudget budget = find(date, scopeType, scopeId, accountCode);
    if (budget == null) {
      return new BudgetCheckResponse(false, BigDecimal.ZERO, BigDecimal.ZERO, null, date);
    }
    return new BudgetCheckResponse(true, budget.getAmount(), budget.getUsedAmount(),
        budget.getAmount().subtract(budget.getUsedAmount()), date);
  }

  /**
   * 审批通过时占用预算；超出预算直接拒绝，调用方事务回滚。
   */
  @Transactional
  public void checkAndConsume(LocalDate date, String scopeType, UUID scopeId,
      String accountCode, BigDecimal amount) {
    if (amount == null || amount.signum() <= 0) {
      return;
    }
    String type = normalizeScopeType(scopeType);
    UUID id = scopeId == null ? COMPANY_SCOPE_ID : scopeId;
    int year = date == null ? LocalDate.now().getYear() : date.getYear();
    FinanceBudget budget = budgetRepository.findForUpdate(year, type, id, accountCode).orElse(null);
    if (budget == null) {
      return;
    }
    BigDecimal used = budget.getUsedAmount() == null ? BigDecimal.ZERO : budget.getUsedAmount();
    BigDecimal next = used.add(amount);
    if (next.compareTo(budget.getAmount()) > 0) {
      throw new BusinessException("预算不足：科目 " + accountCode + " 年度预算 "
          + budget.getAmount().stripTrailingZeros().toPlainString() + "，已占用 "
          + used.stripTrailingZeros().toPlainString() + "，本次 "
          + amount.stripTrailingZeros().toPlainString());
    }
    budget.setUsedAmount(next);
    budgetRepository.save(budget);
  }

  private FinanceBudget find(LocalDate date, String scopeType, UUID scopeId, String accountCode) {
    int year = date == null ? LocalDate.now().getYear() : date.getYear();
    return budgetRepository.findByFiscalYearAndScopeTypeAndScopeIdAndAccountCode(
        year, normalizeScopeType(scopeType),
        scopeId == null ? COMPANY_SCOPE_ID : scopeId, accountCode).orElse(null);
  }

  private String normalizeScopeType(String value) {
    String type = value == null ? "" : value.trim().toUpperCase();
    if (!SCOPE_COMPANY.equals(type) && !SCOPE_DEPARTMENT.equals(type) && !SCOPE_PROJECT.equals(type)) {
      throw new BusinessException("预算范围只能是 COMPANY/DEPARTMENT/PROJECT");
    }
    return type;
  }

  private BudgetResponse toResponse(FinanceBudget budget) {
    BigDecimal used = budget.getUsedAmount() == null ? BigDecimal.ZERO : budget.getUsedAmount();
    return new BudgetResponse(budget.getId(), budget.getFiscalYear(), budget.getScopeType(),
        budget.getScopeId(), budget.getAccountCode(), budget.getAmount(), used,
        budget.getAmount().subtract(used));
  }
}
