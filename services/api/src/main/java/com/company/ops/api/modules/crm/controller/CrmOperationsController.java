package com.company.ops.api.modules.crm.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.common.api.PageResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.AdvanceOpportunityRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ApplyInvoiceRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ContractResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ConvertQuoteRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.CreateFollowUpRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.CreateChildOrderRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.CreateOpportunityRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.CreateQuoteRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.CustomerProfileResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.FollowUpResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.OpportunityResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.QuoteResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ProcessQuoteApprovalRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ProcessQuoteCustomerResultRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ApproveQuoteCostRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.QuoteConversionResult;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.QuoteCostRequestResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.QuoteRevisionResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ReceivableResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.RecordReceiptRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.RegisterInvoiceRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.RequestQuoteCostRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.RenewalResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.SubmitQuoteCostRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.UpdateQuoteRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.CreateContractChangeRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ContractChangeResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ApprovalActionRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.UpdateContractRequest;

import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.UpdateReceivableRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.OwnerDepartmentResponse;
import com.company.ops.api.modules.crm.service.CrmOperationsService;
import com.company.ops.api.modules.crm.service.CrmOpportunityService;
import com.company.ops.api.modules.crm.service.CrmExportService;
import com.company.ops.api.modules.crm.service.CrmInvoiceService;
import com.company.ops.api.modules.crm.dto.CreateCustomerRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/crm")
public class CrmOperationsController {

  private final CrmOperationsService crmOperationsService;
  private final CrmOpportunityService crmOpportunityService;
  private final CrmExportService crmExportService;
  private final CrmInvoiceService crmInvoiceService;

  public CrmOperationsController(
      CrmOperationsService crmOperationsService,
      CrmOpportunityService crmOpportunityService,
      CrmExportService crmExportService,
      CrmInvoiceService crmInvoiceService) {
    this.crmOperationsService = crmOperationsService;
    this.crmOpportunityService = crmOpportunityService;
    this.crmExportService = crmExportService;
    this.crmInvoiceService = crmInvoiceService;
  }

  @GetMapping("/opportunities")
  @PreAuthorize("hasAuthority('crm:opportunity:view')")
  public ApiResponse<List<OpportunityResponse>> listOpportunities() {
    return ApiResponse.ok(crmOpportunityService.listOpportunities());
  }

  @GetMapping("/departments")
  @PreAuthorize("hasAnyAuthority("
      + "'crm:customer:view','crm:opportunity:view','crm:quote:view','crm:contract:view',"
      + "'crm:followup:view','crm:renewal:view','crm:receivable:view')")
  public ApiResponse<List<OwnerDepartmentResponse>> listOwnerDepartments() {
    return ApiResponse.ok(crmOperationsService.listOwnerDepartments());
  }

  @GetMapping("/opportunities/{id}")
  @PreAuthorize("hasAuthority('crm:opportunity:view')")
  public ApiResponse<OpportunityResponse> getOpportunity(@PathVariable UUID id) {
    return ApiResponse.ok(crmOpportunityService.getOpportunity(id));
  }

  @PostMapping("/opportunities")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('crm:opportunity:create')")
  public ApiResponse<OpportunityResponse> createOpportunity(
      @Valid @RequestBody CreateOpportunityRequest request
  ) {
    return ApiResponse.ok(crmOpportunityService.createOpportunity(request));
  }

  @PostMapping("/opportunities/{id}/advance")
  @PreAuthorize("hasAuthority('crm:opportunity:update')")
  public ApiResponse<OpportunityResponse> advanceOpportunity(
      @PathVariable UUID id,
      @Valid @RequestBody AdvanceOpportunityRequest request
  ) {
    return ApiResponse.ok(crmOpportunityService.advanceOpportunity(id, request));
  }

  @GetMapping("/quotes")
  @PreAuthorize("hasAuthority('crm:quote:view')")
  public ApiResponse<List<QuoteResponse>> listQuotes() {
    return ApiResponse.ok(crmOperationsService.listQuotes());
  }

  @GetMapping("/quotes/{id}")
  @PreAuthorize("hasAuthority('crm:quote:view')")
  public ApiResponse<QuoteResponse> getQuote(@PathVariable UUID id) {
    return ApiResponse.ok(crmOperationsService.getQuote(id));
  }

  @PostMapping("/quotes")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('crm:quote:create')")
  public ApiResponse<QuoteResponse> createQuote(@Valid @RequestBody CreateQuoteRequest request) {
    return ApiResponse.ok(crmOperationsService.createQuote(request));
  }

  @PutMapping("/quotes/{id}")
  @PreAuthorize("hasAuthority('crm:quote:update')")
  public ApiResponse<QuoteResponse> updateQuote(
      @PathVariable UUID id,
      @Valid @RequestBody UpdateQuoteRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.updateQuote(id, request));
  }

  @GetMapping("/quotes/{id}/revisions")
  @PreAuthorize("hasAuthority('crm:quote:view')")
  public ApiResponse<List<QuoteRevisionResponse>> listQuoteRevisions(@PathVariable UUID id) {
    return ApiResponse.ok(crmOperationsService.listQuoteRevisions(id));
  }

  @PostMapping("/quotes/{id}/cost-requests")
  @PreAuthorize("hasAuthority('crm:quote:update')")
  public ApiResponse<QuoteCostRequestResponse> requestQuoteCost(
      @PathVariable UUID id,
      @Valid @RequestBody RequestQuoteCostRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.requestQuoteCost(id, request));
  }

  @GetMapping("/quotes/{id}/cost-requests")
  @PreAuthorize("hasAuthority('crm:quote:view')")
  public ApiResponse<List<QuoteCostRequestResponse>> listQuoteCostRequests(@PathVariable UUID id) {
    return ApiResponse.ok(crmOperationsService.listQuoteCostRequests(id));
  }

  @PutMapping("/quote-cost-requests/{id}")
  @PreAuthorize("hasAuthority('crm:quote:cost')")
  public ApiResponse<QuoteCostRequestResponse> submitQuoteCost(
      @PathVariable UUID id,
      @Valid @RequestBody SubmitQuoteCostRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.submitQuoteCost(id, request));
  }

  @PostMapping("/quote-cost-requests/{id}/approval")
  @PreAuthorize("hasAuthority('crm:quote:cost')")
  public ApiResponse<QuoteCostRequestResponse> approveQuoteCost(
      @PathVariable UUID id,
      @Valid @RequestBody ApproveQuoteCostRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.approveQuoteCost(id, request));
  }

  @PostMapping("/quotes/{id}/submit")
  @PreAuthorize("hasAuthority('crm:quote:submit')")
  public ApiResponse<QuoteResponse> submitQuote(@PathVariable UUID id) {
    return ApiResponse.ok(crmOperationsService.submitQuote(id));
  }

  @PostMapping("/quotes/{id}/approval")
  @PreAuthorize("hasAuthority('crm:quote:approve') and @approvalFlowSecurity.canApprove('QUOTE')")
  public ApiResponse<QuoteResponse> processQuoteApproval(
      @PathVariable UUID id,
      @Valid @RequestBody ProcessQuoteApprovalRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.processQuoteApproval(id, request));
  }

  @PostMapping("/quotes/{id}/customer-result")
  @PreAuthorize("hasAuthority('crm:quote:customer-result')")
  public ApiResponse<QuoteResponse> processQuoteCustomerResult(
      @PathVariable UUID id,
      @Valid @RequestBody ProcessQuoteCustomerResultRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.processQuoteCustomerResult(id, request));
  }

  @PostMapping("/quotes/{id}/convert")
  @PreAuthorize("hasAuthority('crm:quote:convert')")
  public ApiResponse<QuoteConversionResult> convertQuote(
      @PathVariable UUID id,
      @Valid @RequestBody ConvertQuoteRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.convertQuote(id, request));
  }

  @GetMapping("/contracts")
  @PreAuthorize("hasAuthority('crm:contract:view')")
  public ApiResponse<List<ContractResponse>> listContracts() {
    return ApiResponse.ok(crmOperationsService.listContracts());
  }

  @GetMapping("/contracts/{id}")
  @PreAuthorize("hasAnyAuthority('crm:contract:view', 'finance:receivable:view')")
  public ApiResponse<ContractResponse> getContract(@PathVariable UUID id) {
    return ApiResponse.ok(crmOperationsService.getContract(id));
  }

  @PostMapping("/contracts/{id}/approval")
  @PreAuthorize("hasAuthority('crm:contract:update') and @approvalFlowSecurity.canApprove('CONTRACT')")
  public ApiResponse<ContractResponse> approveContract(
      @PathVariable UUID id,
      @Valid @RequestBody ApprovalActionRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.approveContract(id, request.operatorName(), request.comment()));
  }

  @PostMapping("/contracts/{id}/signed-doc-approval")
  @PreAuthorize("hasAuthority('crm:contract:update')")
  public ApiResponse<ContractResponse> submitSignedDocumentApproval(
      @PathVariable UUID id,
      @Valid @RequestBody ApprovalActionRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.submitSignedDocumentApproval(id, request.operatorName(), request.comment()));
  }

  @GetMapping("/follow-ups")
  @PreAuthorize("hasAuthority('crm:followup:view')")
  public ApiResponse<List<FollowUpResponse>> listFollowUps() {
    return ApiResponse.ok(crmOperationsService.listFollowUps());
  }

  @PostMapping("/follow-ups")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('crm:followup:create')")
  public ApiResponse<FollowUpResponse> createFollowUp(
      @Valid @RequestBody CreateFollowUpRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.createFollowUp(request));
  }

  @GetMapping("/renewals")
  @PreAuthorize("hasAuthority('crm:renewal:view')")
  public ApiResponse<List<RenewalResponse>> listRenewals() {
    return ApiResponse.ok(crmOperationsService.listRenewals());
  }

  @GetMapping("/receivables")
  @PreAuthorize("hasAuthority('crm:receivable:view')")
  public ApiResponse<PageResponse<ReceivableResponse>> listReceivables(
      @org.springframework.web.bind.annotation.RequestParam(required = false) UUID contractId,
      @org.springframework.data.web.PageableDefault(size = 100) org.springframework.data.domain.Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(crmOperationsService.listReceivables(contractId, pageable)));
  }

  @PostMapping("/receivables/{id}/invoice")
  @PreAuthorize("hasAuthority('crm:receivable:invoice')")
  public ApiResponse<ReceivableResponse> registerInvoice(
      @PathVariable UUID id,
      @Valid @RequestBody RegisterInvoiceRequest request
  ) {
    return ApiResponse.ok(crmInvoiceService.registerInvoice(id, request));
  }

  @PostMapping("/receivables/{id}/invoice-request")
  @PreAuthorize("hasAnyAuthority('crm:receivable:invoice', 'crm:receivable:view')")
  public ApiResponse<ReceivableResponse> applyInvoice(
      @PathVariable UUID id,
      @Valid @RequestBody ApplyInvoiceRequest request
  ) {
    return ApiResponse.ok(crmInvoiceService.applyInvoice(id, request));
  }


  @PutMapping("/receivables/{id}")
  @PreAuthorize("hasAuthority('crm:receivable:update')")
  public ApiResponse<ReceivableResponse> updateReceivable(
      @PathVariable UUID id,
      @Valid @RequestBody UpdateReceivableRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.updateReceivable(id, request));
  }

  @PostMapping("/receivables/{id}/receipts")
  @PreAuthorize("hasAuthority('crm:receivable:settle')")
  public ApiResponse<ReceivableResponse> recordReceipt(
      @PathVariable UUID id,
      @Valid @RequestBody RecordReceiptRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.recordReceipt(id, request));
  }

  @DeleteMapping("/opportunities/{id}")
  @PreAuthorize("hasAuthority('crm:opportunity:delete')")
  public ApiResponse<Void> deleteOpportunity(@PathVariable UUID id) {
    crmOpportunityService.deleteOpportunity(id);
    return ApiResponse.ok();
  }

  @DeleteMapping("/quotes/{id}")
  @PreAuthorize("hasAuthority('crm:quote:delete')")
  public ApiResponse<Void> deleteQuote(@PathVariable UUID id) {
    crmOperationsService.deleteQuote(id);
    return ApiResponse.ok();
  }

  @DeleteMapping("/contracts/{id}")
  @PreAuthorize("hasAuthority('crm:contract:delete')")
  public ApiResponse<Void> deleteContract(@PathVariable UUID id) {
    crmOperationsService.deleteContract(id);
    return ApiResponse.ok();
  }

  @DeleteMapping("/follow-ups/{id}")
  @PreAuthorize("hasAuthority('crm:followup:delete')")
  public ApiResponse<Void> deleteFollowUp(@PathVariable UUID id) {
    crmOperationsService.deleteFollowUp(id);
    return ApiResponse.ok();
  }

  @GetMapping("/profiles")
  @PreAuthorize("hasAuthority('crm:profile:view')")
  public ApiResponse<List<CustomerProfileResponse>> listCustomerProfiles() {
    return ApiResponse.ok(crmOperationsService.listCustomerProfiles());
  }

  @GetMapping("/contracts/{id}/changes")
  @PreAuthorize("hasAnyAuthority('crm:contract:view', 'finance:receivable:view')")
  public ApiResponse<List<ContractChangeResponse>> listContractChanges(@PathVariable UUID id) {
    return ApiResponse.ok(crmOperationsService.listContractChanges(id));
  }

  @PostMapping("/contracts/{id}/changes")
  @PreAuthorize("hasAuthority('crm:contract:update')")
  public ApiResponse<ContractChangeResponse> createContractChange(
      @PathVariable UUID id,
      @Valid @RequestBody CreateContractChangeRequest request
  ) {
    CreateContractChangeRequest full = new CreateContractChangeRequest(
        request.changeData(), request.reason(), request.requestedBy());
    return ApiResponse.ok(crmOperationsService.createContractChangeRequest(id, full));
  }

  @PostMapping("/contract-changes/{id}/approve")
  @PreAuthorize("hasAuthority('crm:contract:update') and @approvalFlowSecurity.canApprove('CONTRACT_CHANGE')")
  public ApiResponse<ContractChangeResponse> approveContractChange(
      @PathVariable UUID id,
      @Valid @RequestBody ApprovalActionRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.approveContractChange(id, request.operatorName(), request.comment()));
  }

  @PutMapping("/opportunities/{id}")
  @PreAuthorize("hasAuthority('crm:opportunity:update')")
  public ApiResponse<OpportunityResponse> updateOpportunity(
      @PathVariable UUID id,
      @Valid @RequestBody CreateOpportunityRequest request
  ) {
    return ApiResponse.ok(crmOpportunityService.updateOpportunity(id, request));
  }

  @PutMapping("/contracts/{id}")
  @PreAuthorize("hasAuthority('crm:contract:update')")
  public ApiResponse<ContractResponse> updateContract(
      @PathVariable UUID id,
      @Valid @RequestBody UpdateContractRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.updateContract(id, request));
  }

  @PostMapping("/contracts/{id}/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('crm:contract:create')")
  public ApiResponse<ContractResponse> createChildOrder(
      @PathVariable UUID id,
      @Valid @RequestBody CreateChildOrderRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.createChildOrder(id, request));
  }

  @GetMapping("/contracts/{id}/orders")
  @PreAuthorize("hasAuthority('crm:contract:view')")
  public ApiResponse<PageResponse<ContractResponse>> listChildOrders(
      @PathVariable UUID id,
      @org.springframework.data.web.PageableDefault(size = 20, sort = "startDate",
          direction = org.springframework.data.domain.Sort.Direction.DESC)
      org.springframework.data.domain.Pageable pageable
  ) {
    return ApiResponse.ok(PageResponse.from(crmOperationsService.listChildOrders(id, pageable)));
  }


  @PostMapping("/contracts/{id}/renew")
  @PreAuthorize("hasAuthority('crm:contract:create')")
  public ApiResponse<ContractResponse> renewContract(@PathVariable UUID id) {
    return ApiResponse.ok(crmOperationsService.renewContract(id));
  }
  @PostMapping("/contract-changes/{id}/reject")
  @PreAuthorize("hasAuthority('crm:contract:update') and @approvalFlowSecurity.canApprove('CONTRACT_CHANGE')")
  public ApiResponse<ContractChangeResponse> rejectContractChange(
      @PathVariable UUID id,
      @Valid @RequestBody ApprovalActionRequest request
  ) {
    return ApiResponse.ok(crmOperationsService.rejectContractChange(id, request.operatorName(), request.comment()));
  }

  @GetMapping("/export/customers")
  @PreAuthorize("hasAuthority('crm:customer:view')")
  public org.springframework.http.ResponseEntity<org.springframework.core.io.Resource> exportCustomers() {
    var resource = crmExportService.exportCustomersExcel();
    return org.springframework.http.ResponseEntity.ok()
        .contentType(org.springframework.http.MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"crm-customers.xlsx\"")
        .body(resource);
  }

  @GetMapping("/export/contracts")
  @PreAuthorize("hasAuthority('crm:contract:view')")
  public org.springframework.http.ResponseEntity<org.springframework.core.io.Resource> exportContracts() {
    var resource = crmExportService.exportContractsExcel();
    return org.springframework.http.ResponseEntity.ok()
        .contentType(org.springframework.http.MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"crm-contracts.xlsx\"")
        .body(resource);
  }

}
