package com.company.ops.api.modules.finance.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.modules.finance.dto.BudgetDtos.BudgetCheckResponse;
import com.company.ops.api.modules.finance.dto.BudgetDtos.BudgetResponse;
import com.company.ops.api.modules.finance.dto.BudgetDtos.SaveBudgetRequest;
import com.company.ops.api.modules.finance.service.BudgetService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/finance/budgets")
public class BudgetController {

  private final BudgetService budgetService;

  public BudgetController(BudgetService budgetService) {
    this.budgetService = budgetService;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('finance:operations:view')")
  public ApiResponse<List<BudgetResponse>> list(@RequestParam(required = false) Integer fiscalYear) {
    return ApiResponse.ok(budgetService.list(fiscalYear));
  }

  @PostMapping
  @PreAuthorize("hasAuthority('finance:operations:manage')")
  public ApiResponse<BudgetResponse> save(@Valid @RequestBody SaveBudgetRequest request) {
    return ApiResponse.ok(budgetService.save(request));
  }

  @GetMapping("/check")
  @PreAuthorize("hasAuthority('finance:operations:view')")
  public ApiResponse<BudgetCheckResponse> check(
      @RequestParam String scopeType,
      @RequestParam(required = false) UUID scopeId,
      @RequestParam String accountCode,
      @RequestParam BigDecimal amount,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
  ) {
    return ApiResponse.ok(budgetService.preview(date, scopeType, scopeId, accountCode, amount));
  }
}
