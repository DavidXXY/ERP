package com.company.ops.api.modules.office.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.common.api.PageResponse;
import com.company.ops.api.modules.office.domain.DocumentFile;
import com.company.ops.api.modules.office.dto.OfficeDtos.AuditResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalAddSignRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalTransferRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalWithdrawRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalReturnRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.ApprovalResubmitRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.CompleteOutsourceRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.CreateApprovalRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.CreateExpenseRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.CreateOutsourceRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.CreateSealRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.CreateTravelRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.DocumentResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.ExpenseResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.NotificationResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.OfficeOverview;
import com.company.ops.api.modules.office.dto.OfficeDtos.OfficeReferenceResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.PayExpenseRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.OutsourceResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.SealResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.TravelResponse;
import com.company.ops.api.modules.office.dto.OfficeDtos.ProcessApprovalRequest;
import com.company.ops.api.modules.office.dto.OfficeDtos.SupplierOption;
import com.company.ops.api.modules.office.dto.OfficeDtos.WorkbenchResponse;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionRequest;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDecisionDtos.UnifiedApprovalDecisionResponse;
import com.company.ops.api.modules.office.dto.UnifiedApprovalDtos.UnifiedApprovalItem;
import com.company.ops.api.modules.office.service.UnifiedApprovalActionService;
import com.company.ops.api.modules.office.service.UnifiedApprovalService;
import com.company.ops.api.modules.office.service.OfficeService;
import com.company.ops.api.modules.office.service.OfficeDocumentService;
import com.company.ops.api.modules.office.service.OfficeNotificationService;
import com.company.ops.api.modules.office.service.ReminderScheduler;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.util.ArrayList;

@RestController @RequestMapping("/api/office")
public class OfficeController {
  private final OfficeService service;
  private final OfficeDocumentService documentService;
  private final ReminderScheduler reminderScheduler;
  private final UnifiedApprovalService unifiedApprovalService;
  private final UnifiedApprovalActionService unifiedApprovalActionService;
  private final OfficeNotificationService notificationService;
  public OfficeController(OfficeService service, OfficeDocumentService documentService, ReminderScheduler reminderScheduler, UnifiedApprovalService unifiedApprovalService,
      UnifiedApprovalActionService unifiedApprovalActionService, OfficeNotificationService notificationService) { this.service = service; this.documentService = documentService; this.reminderScheduler = reminderScheduler; this.unifiedApprovalService = unifiedApprovalService;
    this.unifiedApprovalActionService = unifiedApprovalActionService; this.notificationService = notificationService; }

  @GetMapping("/overview") @PreAuthorize("hasAuthority('office:view')")
  public ApiResponse<OfficeOverview> overview() { return ApiResponse.ok(service.overview()); }
  @GetMapping("/workbench") @PreAuthorize("hasAnyAuthority('office:view', 'office:approval:view', 'office:notification:view')")
  public ApiResponse<WorkbenchResponse> workbench() { return ApiResponse.ok(service.workbench()); }
  @GetMapping("/references") @PreAuthorize("hasAnyAuthority('office:view', 'office:expense:create', 'office:outsource:create', 'office:travel:create', 'office:seal:create')")
  public ApiResponse<OfficeReferenceResponse> references() { return ApiResponse.ok(service.references()); }
  @GetMapping("/approvals") @PreAuthorize("hasAuthority('office:approval:view')")
  public ApiResponse<PageResponse<ApprovalResponse>> approvals(
      @org.springframework.data.web.PageableDefault(size = 100) org.springframework.data.domain.Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(service.listApprovals(pageable)));
  }
  @GetMapping("/approvals/unified") @PreAuthorize("hasAuthority('office:approval:view')")
  public ApiResponse<List<UnifiedApprovalItem>> unifiedApprovals() { return ApiResponse.ok(unifiedApprovalService.listPending()); }
  @PostMapping("/approvals/unified/{sourceType}/{id}/decision")
  @PreAuthorize("@unifiedApprovalActionService.canDecide(#sourceType)")
  public ApiResponse<UnifiedApprovalDecisionResponse> decideUnifiedApproval(
      @PathVariable String sourceType, @PathVariable UUID id,
      @Valid @RequestBody UnifiedApprovalDecisionRequest request) {
    return ApiResponse.ok(unifiedApprovalActionService.decide(sourceType, id, request.decision(), request.comment()));
  }
  @GetMapping("/approvals/{id}") @PreAuthorize("hasAnyAuthority('office:approval:view', 'office:approval:create')")
  public ApiResponse<ApprovalResponse> approval(@PathVariable UUID id) { return ApiResponse.ok(service.getApproval(id)); }
  @PostMapping("/approvals") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('office:approval:create')")
  public ApiResponse<ApprovalResponse> createApproval(@Valid @RequestBody CreateApprovalRequest request) { return ApiResponse.ok(service.createApproval(request)); }
  @PostMapping("/approvals/{id}/process") @PreAuthorize("hasAuthority('office:approval:process')")
  public ApiResponse<ApprovalResponse> process(@PathVariable UUID id, @Valid @RequestBody ProcessApprovalRequest request) { return ApiResponse.ok(service.processApproval(id, request)); }
  @PostMapping("/approvals/{id}/transfer") @PreAuthorize("hasAuthority('office:approval:process')")
  public ApiResponse<ApprovalResponse> transfer(@PathVariable UUID id, @Valid @RequestBody ApprovalTransferRequest request) { return ApiResponse.ok(service.transferApproval(id, request)); }
  @PostMapping("/approvals/{id}/add-sign") @PreAuthorize("hasAuthority('office:approval:process')")
  public ApiResponse<ApprovalResponse> addSign(@PathVariable UUID id, @Valid @RequestBody ApprovalAddSignRequest request) { return ApiResponse.ok(service.addSignApproval(id, request)); }
  @PostMapping("/approvals/{id}/withdraw") @PreAuthorize("hasAuthority('office:approval:create')")
  public ApiResponse<ApprovalResponse> withdraw(@PathVariable UUID id, @Valid @RequestBody ApprovalWithdrawRequest request) { return ApiResponse.ok(service.withdrawApproval(id, request)); }
  @PostMapping("/approvals/{id}/return") @PreAuthorize("hasAuthority('office:approval:process')")
  public ApiResponse<ApprovalResponse> returnApproval(@PathVariable UUID id, @Valid @RequestBody ApprovalReturnRequest request) { return ApiResponse.ok(service.returnApproval(id, request)); }
  @PostMapping("/approvals/{id}/resubmit") @PreAuthorize("hasAuthority('office:approval:create')")
  public ApiResponse<ApprovalResponse> resubmit(@PathVariable UUID id, @Valid @RequestBody ApprovalResubmitRequest request) { return ApiResponse.ok(service.resubmitApproval(id, request)); }
  @GetMapping("/expenses") @PreAuthorize("hasAuthority('office:expense:view')")
  public ApiResponse<List<ExpenseResponse>> expenses() { return ApiResponse.ok(service.listExpenses()); }
  @PostMapping("/expenses") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('office:expense:create')")
  public ApiResponse<ExpenseResponse> createExpense(@Valid @RequestBody CreateExpenseRequest request) { return ApiResponse.ok(service.createExpense(request)); }
  @PostMapping("/expenses/{id}/pay") @PreAuthorize("hasAuthority('finance:payment:execute')")
  public ApiResponse<ExpenseResponse> payExpense(@PathVariable UUID id, @Valid @RequestBody PayExpenseRequest request) { return ApiResponse.ok(service.payExpense(id, request)); }
  @GetMapping("/outsourcing") @PreAuthorize("hasAuthority('office:outsource:view')")
  public ApiResponse<List<OutsourceResponse>> outsourcing() { return ApiResponse.ok(service.listOutsource()); }
  @PostMapping("/outsourcing") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('office:outsource:create')")
  public ApiResponse<OutsourceResponse> createOutsource(@Valid @RequestBody CreateOutsourceRequest request) { return ApiResponse.ok(service.createOutsource(request)); }
  @PostMapping("/outsourcing/{id}/complete") @PreAuthorize("hasAuthority('office:outsource:complete')")
  public ApiResponse<OutsourceResponse> completeOutsource(@PathVariable UUID id, @Valid @RequestBody CompleteOutsourceRequest request) { return ApiResponse.ok(service.completeOutsource(id, request)); }
  @GetMapping("/travels") @PreAuthorize("hasAuthority('office:travel:view')")
  public ApiResponse<List<TravelResponse>> travels() { return ApiResponse.ok(service.listTravels()); }
  @PostMapping("/travels") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('office:travel:create')")
  public ApiResponse<TravelResponse> createTravel(@Valid @RequestBody CreateTravelRequest request) { return ApiResponse.ok(service.createTravel(request)); }
  @GetMapping("/seals") @PreAuthorize("hasAuthority('office:seal:view')")
  public ApiResponse<List<SealResponse>> seals() { return ApiResponse.ok(service.listSeals()); }
  @PostMapping(value = "/seals", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAuthority('office:seal:create')")
  public ApiResponse<SealResponse> createSeal(
      @Valid @RequestPart("request") CreateSealRequest request,
      @RequestPart("files") List<MultipartFile> files) {
    return ApiResponse.ok(service.createSeal(request, files));
  }
  @PostMapping("/seals/{id}/return") @PreAuthorize("hasAuthority('office:seal:return')")
  public ApiResponse<SealResponse> returnSeal(@PathVariable UUID id) { return ApiResponse.ok(service.returnSeal(id)); }
  @GetMapping("/suppliers") @PreAuthorize("hasAnyAuthority('office:view', 'office:outsource:create')")
  public ApiResponse<List<SupplierOption>> suppliers() { return ApiResponse.ok(service.suppliers()); }
  @GetMapping("/documents") @PreAuthorize("hasAuthority('office:document:view')")
  public ApiResponse<List<DocumentResponse>> documents() { return ApiResponse.ok(documentService.listDocuments()); }
  @GetMapping("/documents/search") @PreAuthorize("hasAuthority('office:document:view')")
  public ApiResponse<PageResponse<DocumentResponse>> searchDocuments(
      @RequestParam(required = false) String bizType,
      @RequestParam(required = false) UUID bizId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    if (size < 1 || size > 100) { size = 20; }
    return ApiResponse.ok(PageResponse.from(documentService.listDocuments(bizType, bizId, page, size)));
  }
  @GetMapping("/documents/by-biz")
  @PreAuthorize("hasAuthority('office:document:view') or (hasAuthority('procurement:view') and @officeDocumentSecurity.isProcurementBizType(#bizType))")
  public ApiResponse<List<DocumentResponse>> documentsByBiz(
      @RequestParam String bizType, @RequestParam(required = false) UUID bizId) {
    return ApiResponse.ok(documentService.listDocumentsByBiz(bizType, bizId));
  }
  @GetMapping("/documents/count")
  @PreAuthorize("hasAuthority('office:document:view') or (hasAuthority('procurement:view') and @officeDocumentSecurity.isProcurementBizType(#bizType))")
  public ApiResponse<Long> documentCount(
      @RequestParam String bizType, @RequestParam(required = false) UUID bizId) {
    return ApiResponse.ok(documentService.getDocumentCount(bizType, bizId));
  }
  @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('office:document:upload') or (hasAuthority('procurement:purchase:create') and @officeDocumentSecurity.isProcurementBizType(#bizType))")
  public ApiResponse<DocumentResponse> upload(@RequestParam String bizType, @RequestParam(required = false) UUID bizId, @RequestPart MultipartFile file) { return ApiResponse.ok(documentService.storeDocument(bizType, bizId, file)); }
  @PostMapping(value = "/documents/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('office:document:upload') or (hasAuthority('procurement:purchase:create') and @officeDocumentSecurity.isProcurementBizType(#bizType))")
  public ApiResponse<List<DocumentResponse>> uploadBatch(@RequestParam String bizType, @RequestParam(required = false) UUID bizId, @RequestPart List<MultipartFile> files) { return ApiResponse.ok(documentService.storeDocuments(bizType, bizId, files)); }
  @GetMapping("/documents/{id}/download")
  @PreAuthorize("hasAuthority('office:document:view') or (hasAuthority('procurement:view') and @officeDocumentSecurity.isProcurementDocument(#id)) or (hasAuthority('office:seal:view') and @officeDocumentSecurity.isSealDocument(#id))")
  public ResponseEntity<Resource> download(@PathVariable UUID id) {
    DocumentFile item = documentService.requireDocument(id); Resource resource = documentService.loadDocument(item);
    return ResponseEntity.ok().contentType(item.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(item.getContentType()))
        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(item.getFileName(), StandardCharsets.UTF_8).build().toString())
        .body(resource);
  }
  @GetMapping("/documents/{id}/preview")
  @PreAuthorize("hasAuthority('office:document:view') or (hasAuthority('procurement:view') and @officeDocumentSecurity.isProcurementDocument(#id)) or (hasAuthority('office:seal:view') and @officeDocumentSecurity.isSealDocument(#id))")
  public ResponseEntity<Resource> preview(@PathVariable UUID id) {
    DocumentFile item = documentService.requireDocument(id); Resource resource = documentService.loadDocumentForPreview(item);
    String contentType = item.getContentType() != null && (item.getContentType().startsWith("image/") || item.getContentType().equals("application/pdf"))
        ? item.getContentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;
    return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(item.getFileName(), StandardCharsets.UTF_8).build().toString())
        .body(resource);
  }
  @PutMapping("/documents/{id}") @PreAuthorize("hasAuthority('office:document:upload')")
  public ApiResponse<DocumentResponse> updateDocument(@PathVariable UUID id, @RequestParam String fileName) {
    return ApiResponse.ok(documentService.updateDocumentName(id, fileName));
  }
  @DeleteMapping("/documents/{id}") @PreAuthorize("hasAuthority('office:document:delete')")
  public ApiResponse<Void> deleteDocument(@PathVariable UUID id) { documentService.deleteDocument(id); return ApiResponse.ok(); }
  @DeleteMapping("/documents/by-biz") @PreAuthorize("hasAuthority('office:document:delete')")
  public ApiResponse<Void> deleteDocumentsByBiz(@RequestParam String bizType, @RequestParam UUID bizId) {
    documentService.deleteDocumentsByBiz(bizType, bizId); return ApiResponse.ok();
  }
  @GetMapping("/notifications") @PreAuthorize("hasAuthority('office:notification:view')")
  public ApiResponse<PageResponse<NotificationResponse>> notifications(
      @org.springframework.data.web.PageableDefault(size = 50) org.springframework.data.domain.Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(notificationService.notifications(pageable)));
  }
  @PostMapping("/notifications/refresh") @PreAuthorize("hasAuthority('office:notification:view')")
  public ApiResponse<Integer> refreshNotifications() {
    return ApiResponse.ok(reminderScheduler.refresh());
  }

  @GetMapping("/audits") @PreAuthorize("hasAuthority('office:audit:view')")
  public ApiResponse<PageResponse<AuditResponse>> listAudits(
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) java.time.LocalDate startDate,
      @RequestParam(required = false) java.time.LocalDate endDate,
      @org.springframework.data.web.PageableDefault(size = 20, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC) 
      org.springframework.data.domain.Pageable pageable) {
    return ApiResponse.ok(PageResponse.from(service.listAudits(keyword, startDate, endDate, pageable)));
  }

  @GetMapping("/notifications/count") @PreAuthorize("hasAuthority('office:notification:view')")
  public ApiResponse<Integer> unreadNotificationCount() {
    return ApiResponse.<Integer>ok(notificationService.getUnreadNotificationCount());
  }
  @PostMapping("/notifications/{id}/read") @PreAuthorize("hasAuthority('office:notification:view')")
  public ApiResponse<NotificationResponse> readNotification(@PathVariable UUID id) { return ApiResponse.ok(notificationService.readNotification(id)); }
}
