package com.company.ops.api.modules.finance.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.common.api.PageResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ReceivableResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.RecordReceiptRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.RegisterInvoiceRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ReviewInvoiceRequest;
import com.company.ops.api.modules.crm.service.CrmInvoiceService;
import com.company.ops.api.modules.crm.service.CrmOperationsService;
import com.company.ops.api.modules.finance.dto.BatchExecutePaymentRequest;
import com.company.ops.api.modules.finance.dto.BatchPaymentExecutionResult;
import com.company.ops.api.modules.finance.dto.CreatePaymentApplicationRequest;
import com.company.ops.api.modules.finance.dto.CancelPayableRequest;
import com.company.ops.api.modules.finance.dto.CreatePayableAdjustmentRequest;
import com.company.ops.api.modules.finance.dto.ExecutePaymentRequest;
import com.company.ops.api.modules.finance.dto.FinanceOverviewResponse;
import com.company.ops.api.modules.finance.dto.FinancePayableResponse;
import com.company.ops.api.modules.finance.dto.PayableAdjustmentResponse;
import com.company.ops.api.modules.finance.dto.PaymentExecutionResult;
import com.company.ops.api.modules.finance.dto.FinanceReceivableDetailResponse;
import com.company.ops.api.modules.finance.dto.PaymentApplicationResponse;
import com.company.ops.api.modules.finance.dto.PaymentRecordResponse;
import com.company.ops.api.modules.finance.dto.ProcessPaymentApplicationRequest;
import com.company.ops.api.modules.finance.service.FinanceService;
import com.company.ops.api.modules.finance.service.FinanceAnalyticsService;
import com.company.ops.api.modules.finance.dto.FinanceAnalyticsDtos.AdjustTaxInvoiceRequest;
import com.company.ops.api.modules.finance.dto.FinanceAnalyticsDtos.FinanceAnalyticsResponse;
import com.company.ops.api.modules.finance.dto.FinanceAnalyticsDtos.FinanceOrganizationNode;
import com.company.ops.api.modules.finance.dto.FinanceAnalyticsDtos.TaxInvoiceLine;
import com.company.ops.api.modules.finance.dto.FinanceContributionDtos.ContributionSalesperson;
import com.company.ops.api.modules.finance.dto.FinanceContributionDtos.FinanceContributionResponse;
import com.company.ops.api.modules.finance.service.FinanceContributionService;
import com.company.ops.api.modules.finance.service.FinanceOrganizationScopeService;
import com.company.ops.api.modules.system.service.ApprovalFlowSecurity;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

  private final FinanceService financeService;
  private final CrmOperationsService crmOperationsService;
  private final CrmInvoiceService crmInvoiceService;
  private final ApprovalFlowSecurity approvalFlowSecurity;
  private final FinanceAnalyticsService analyticsService;
  private final FinanceOrganizationScopeService organizationScopeService;
  private final FinanceContributionService contributionService;

  public FinanceController(
      FinanceService financeService,
      CrmOperationsService crmOperationsService,
      CrmInvoiceService crmInvoiceService,
      ApprovalFlowSecurity approvalFlowSecurity,
      FinanceAnalyticsService analyticsService,
      FinanceOrganizationScopeService organizationScopeService,
      FinanceContributionService contributionService
  ) {
    this.financeService = financeService;
    this.crmOperationsService = crmOperationsService;
    this.crmInvoiceService = crmInvoiceService;
    this.approvalFlowSecurity = approvalFlowSecurity;
    this.analyticsService = analyticsService;
    this.organizationScopeService = organizationScopeService;
    this.contributionService = contributionService;
  }

  @GetMapping("/overview")
  @PreAuthorize("hasAuthority('finance:view')")
  public ApiResponse<FinanceOverviewResponse> overview() {
    return ApiResponse.ok(financeService.overview());
  }

  @GetMapping("/analytics")
  @PreAuthorize("hasAuthority('finance:view')")
  public ApiResponse<FinanceAnalyticsResponse> analytics(
      @RequestParam(required = false) LocalDate asOf,
      @RequestParam(required = false) Integer year,
      @RequestParam(required = false) UUID organizationId,
      @RequestParam(defaultValue = "true") boolean includeDescendants) {
    return ApiResponse.ok(analyticsService.analytics(
        asOf, year, organizationId, includeDescendants));
  }

  @GetMapping("/organizations")
  @PreAuthorize("hasAuthority('finance:view')")
  public ApiResponse<List<FinanceOrganizationNode>> organizations() {
    return ApiResponse.ok(organizationScopeService.visibleOrganizations());
  }

  @GetMapping("/contribution/salespeople")
  @PreAuthorize("hasAuthority('finance:view')")
  public ApiResponse<List<ContributionSalesperson>> contributionSalespeople(
      @RequestParam(required = false) UUID organizationId,
      @RequestParam(defaultValue = "true") boolean includeDescendants) {
    return ApiResponse.ok(contributionService.salespeople(organizationId, includeDescendants));
  }

  @GetMapping("/contribution/analytics")
  @PreAuthorize("hasAuthority('finance:view')")
  public ApiResponse<FinanceContributionResponse> contributionAnalytics(
      @RequestParam(defaultValue = "ORGANIZATION") String subjectType,
      @RequestParam(required = false) UUID subjectId,
      @RequestParam(defaultValue = "true") boolean includeDescendants,
      @RequestParam(required = false) LocalDate asOf,
      @RequestParam(required = false) Integer year) {
    return ApiResponse.ok(contributionService.analytics(
        subjectType, subjectId, includeDescendants, asOf, year));
  }

  @GetMapping("/tax-ledger")
  @PreAuthorize("hasAuthority('finance:tax:view')")
  public ApiResponse<List<TaxInvoiceLine>> taxLedger(
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to,
      @RequestParam(required = false) String side,
      @RequestParam(required = false) String status) {
    return ApiResponse.ok(analyticsService.taxLedger(from, to, side, status));
  }

  @PostMapping("/tax-ledger/{side}/{id}/adjust")
  @PreAuthorize("hasAuthority('finance:tax:manage')")
  public ApiResponse<TaxInvoiceLine> adjustTaxInvoice(
      @PathVariable String side,
      @PathVariable UUID id,
      @Valid @RequestBody AdjustTaxInvoiceRequest request) {
    return ApiResponse.ok(analyticsService.adjustTaxInvoice(side, id, request));
  }

  @GetMapping("/receivables")
  @PreAuthorize("hasAuthority('finance:receivable:view')")
  public ApiResponse<PageResponse<ReceivableResponse>> listReceivables(
      @PageableDefault(size = 100) Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(crmOperationsService.listReceivables(null, pageable)));
  }

  @GetMapping("/receivables/{id}")
  @PreAuthorize("hasAuthority('finance:receivable:view')")
  public ApiResponse<FinanceReceivableDetailResponse> getReceivable(@PathVariable UUID id) {
    return ApiResponse.ok(financeService.getReceivableDetail(id));
  }

  @PostMapping("/receivables/{id}/invoice")
  @PreAuthorize("hasAuthority('finance:receivable:invoice')")
  public ApiResponse<ReceivableResponse> registerInvoice(
      @PathVariable UUID id,
      @Valid @RequestBody RegisterInvoiceRequest request
  ) {
    return ApiResponse.ok(crmInvoiceService.registerInvoice(id, request));
  }

  @PostMapping("/receivables/{id}/invoice-review")
  @PreAuthorize("hasAuthority('finance:receivable:invoice')")
  public ApiResponse<ReceivableResponse> reviewInvoice(
      @PathVariable UUID id,
      @Valid @RequestBody ReviewInvoiceRequest request
  ) {
    return ApiResponse.ok(crmInvoiceService.reviewInvoice(id, request));
  }

  @PostMapping("/receivables/{id}/receipts")
  @PreAuthorize("hasAuthority('finance:receivable:collect')")
  public ApiResponse<ReceivableResponse> recordReceipt(
      @PathVariable UUID id,
      @Valid @RequestBody RecordReceiptRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.recordReceipt(id, request));
  }

  @GetMapping("/payables")
  @PreAuthorize("hasAuthority('finance:payable:view')")
  public ApiResponse<PageResponse<FinancePayableResponse>> listPayables(
      @PageableDefault(size = 100) Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(financeService.listPayables(pageable)));
  }

  @GetMapping("/payment-applications")
  @PreAuthorize("hasAnyAuthority('finance:payable:view', 'finance:payment:approve', 'finance:payment:execute')")
  public ApiResponse<PageResponse<PaymentApplicationResponse>> listApplications(
      @PageableDefault(size = 100) Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(financeService.listApplications(pageable)));
  }

  @GetMapping("/payment-applications/can-approve")
  @PreAuthorize("hasAnyAuthority('finance:payable:view', 'finance:payment:approve', 'finance:payment:execute')")
  public ApiResponse<Boolean> canApprovePaymentApplication() {
    return ApiResponse.ok(approvalFlowSecurity.canApprove("PAYMENT"));
  }

  @PostMapping("/payment-applications")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('finance:payment:apply')")
  public ApiResponse<PaymentApplicationResponse> createApplication(
      @Valid @RequestBody CreatePaymentApplicationRequest request
  ) {
    return ApiResponse.ok(financeService.createApplication(request));
  }

  @PostMapping("/payment-applications/{id}/approval")
  @PreAuthorize("hasAuthority('finance:payment:approve') and @approvalFlowSecurity.canApprove('PAYMENT')")
  public ApiResponse<PaymentApplicationResponse> processApplication(
      @PathVariable UUID id,
      @Valid @RequestBody ProcessPaymentApplicationRequest request
  ) {
    return ApiResponse.ok(financeService.processApplication(id, request));
  }

  @PostMapping("/payment-applications/{id}/payment")
  @PreAuthorize("hasAuthority('finance:payment:execute')")
  public ApiResponse<PaymentExecutionResult> executePayment(
      @PathVariable UUID id,
      @Valid @RequestBody ExecutePaymentRequest request
  ) {
    return ApiResponse.ok(financeService.executePayment(id, request));
  }

  @PostMapping("/payment-applications/batch-payment")
  @PreAuthorize("hasAuthority('finance:payment:execute')")
  public ApiResponse<BatchPaymentExecutionResult> executePaymentsBatch(
      @Valid @RequestBody BatchExecutePaymentRequest request
  ) {
    return ApiResponse.ok(financeService.executePaymentsBatch(request));
  }

  @PostMapping("/payables/{id}/cancel")
  @PreAuthorize("hasAuthority('finance:payment:execute')")
  public ApiResponse<FinancePayableResponse> cancelPayable(
      @PathVariable UUID id,
      @Valid @RequestBody CancelPayableRequest request
  ) {
    return ApiResponse.ok(financeService.cancelPayable(id, request));
  }

  @PostMapping("/payables/{id}/adjustments")
  @PreAuthorize("hasAuthority('finance:payment:execute')")
  public ApiResponse<PayableAdjustmentResponse> applyPayableAdjustment(
      @PathVariable UUID id,
      @Valid @RequestBody CreatePayableAdjustmentRequest request
  ) {
    return ApiResponse.ok(financeService.applyPayableAdjustment(id, request));
  }

  @GetMapping("/payables/{id}/adjustments")
  @PreAuthorize("hasAuthority('finance:payable:view')")
  public ApiResponse<List<PayableAdjustmentResponse>> listPayableAdjustments(
      @PathVariable UUID id) {
    return ApiResponse.ok(financeService.listPayableAdjustments(id));
  }

  @GetMapping("/payments")
  @PreAuthorize("hasAnyAuthority('finance:payable:view', 'finance:payment:approve', 'finance:payment:execute')")
  public ApiResponse<PageResponse<PaymentRecordResponse>> listPayments(
      @PageableDefault(size = 100) Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(financeService.listPayments(pageable)));
  }
}
