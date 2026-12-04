package com.company.ops.api.modules.procurement.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.common.api.PageResponse;
import com.company.ops.api.modules.procurement.dto.ConfirmShipmentRequest;
import com.company.ops.api.modules.procurement.dto.CreatePurchaseOrderRequest;
import com.company.ops.api.modules.procurement.dto.CreatePurchaseRequestRequest;
import com.company.ops.api.modules.procurement.dto.CreateReplenishmentRequestRequest;
import com.company.ops.api.modules.procurement.dto.CreateSupplierRequest;
import com.company.ops.api.modules.procurement.dto.GoodsReceiptResponse;
import com.company.ops.api.modules.procurement.dto.FrameworkAgreementQuoteResponse;
import com.company.ops.api.modules.procurement.dto.ImportPurchaseRequestBatchResponse;
import com.company.ops.api.modules.procurement.dto.OrderDocumentResponse;
import com.company.ops.api.modules.procurement.dto.OrderChangeDtos.CreateOrderChangeRequest;
import com.company.ops.api.modules.procurement.dto.OrderChangeDtos.DecideOrderChangeRequest;
import com.company.ops.api.modules.procurement.dto.OrderChangeDtos.OrderChangeResponse;
import com.company.ops.api.modules.procurement.service.ProcurementChangeService;
import com.company.ops.api.modules.procurement.service.ProcurementExportService;
import com.company.ops.api.modules.procurement.dto.ProcessPurchaseRequestApprovalRequest;
import com.company.ops.api.modules.procurement.dto.ProcurementShipmentResponse;
import com.company.ops.api.modules.procurement.dto.ProcurementCostAllocationResponse;
import com.company.ops.api.modules.procurement.dto.ProcurementCostTargetOptionsResponse;
import com.company.ops.api.modules.procurement.dto.ProcurementMatchingResponse;
import com.company.ops.api.modules.procurement.dto.ProcurementPayableResponse;
import com.company.ops.api.modules.procurement.dto.PurchaseAccrualDtos.AccrualSummary;
import com.company.ops.api.modules.procurement.dto.PurchaseAccrualDtos.AccrualView;
import com.company.ops.api.modules.procurement.dto.PurchaseOrderResponse;
import com.company.ops.api.modules.procurement.dto.PurchaseRequestResponse;
import com.company.ops.api.modules.procurement.dto.ReceivePurchaseOrderRequest;
import com.company.ops.api.modules.procurement.dto.ReceivePurchaseOrderResult;
import com.company.ops.api.modules.procurement.dto.ReviewSupplierAdmissionRequest;
import com.company.ops.api.modules.procurement.domain.PurchaseRequestStatus;
import com.company.ops.api.modules.procurement.domain.ApprovalStatus;
import com.company.ops.api.modules.procurement.domain.PayableStatus;
import com.company.ops.api.modules.procurement.domain.ProcurementCostType;
import com.company.ops.api.modules.procurement.domain.PurchaseOrderStatus;
import com.company.ops.api.modules.procurement.dto.ProcurementControlDtos;
import com.company.ops.api.modules.procurement.dto.MergeSupplierResult;
import com.company.ops.api.modules.procurement.dto.SupplierDuplicateResponse;
import com.company.ops.api.modules.procurement.dto.SupplierResponse;
import com.company.ops.api.modules.procurement.service.ProcurementService;
import com.company.ops.api.modules.procurement.service.PurchaseAccrualService;
import com.company.ops.api.modules.procurement.service.ProcurementOrderDocumentService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ContentDisposition;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/procurement")
public class ProcurementController {

  private final ProcurementService procurementService;
  private final ProcurementOrderDocumentService orderDocumentService;
  private final ProcurementChangeService changeService;
  private final ProcurementExportService exportService;
  private final PurchaseAccrualService purchaseAccrualService;

  public ProcurementController(
      ProcurementService procurementService,
      ProcurementOrderDocumentService orderDocumentService,
      ProcurementChangeService changeService,
      ProcurementExportService exportService,
      PurchaseAccrualService purchaseAccrualService
  ) {
    this.procurementService = procurementService;
    this.orderDocumentService = orderDocumentService;
    this.changeService = changeService;
    this.exportService = exportService;
    this.purchaseAccrualService = purchaseAccrualService;
  }

  @GetMapping("/accruals")
  @PreAuthorize("hasAuthority('procurement:payable:view')")
  public ApiResponse<List<AccrualView>> listAccruals(
      @RequestParam int year,
      @RequestParam int month
  ) {
    return ApiResponse.ok(purchaseAccrualService.preview(year, month));
  }

  @PostMapping("/accruals/post")
  @PreAuthorize("hasAuthority('finance:operations:manage')")
  public ApiResponse<AccrualSummary> postAccruals(
      @RequestParam int year,
      @RequestParam int month
  ) {
    return ApiResponse.ok(purchaseAccrualService.post(year, month));
  }

  @PostMapping("/accruals/reverse")
  @PreAuthorize("hasAuthority('finance:operations:manage')")
  public ApiResponse<AccrualSummary> reverseAccruals(
      @RequestParam int year,
      @RequestParam int month
  ) {
    return ApiResponse.ok(purchaseAccrualService.reverse(year, month));
  }

  @GetMapping("/suppliers")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<PageResponse<SupplierResponse>> listSuppliers(
      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
  ) {
    return ApiResponse.ok(PageResponse.from(procurementService.listSuppliers(pageable)));
  }

  @GetMapping("/suppliers/duplicates")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<List<SupplierDuplicateResponse>> supplierDuplicates(
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String creditCode,
      @RequestParam(required = false) UUID excludeId) {
    return ApiResponse.ok(procurementService.supplierDuplicates(name, creditCode, excludeId));
  }

  @PostMapping("/suppliers")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('procurement:supplier:create')")
  public ApiResponse<SupplierResponse> createSupplier(@Valid @RequestBody CreateSupplierRequest request) {
    return ApiResponse.ok(procurementService.createSupplier(request));
  }

  @PostMapping("/suppliers/{id}/merge-into/{targetId}")
  @PreAuthorize("hasAuthority('procurement:supplier:create')")
  public ApiResponse<MergeSupplierResult> mergeSupplier(
      @PathVariable UUID id, @PathVariable UUID targetId) {
    return ApiResponse.ok(procurementService.mergeSupplier(id, targetId));
  }

  @PutMapping("/suppliers/{id}")
  @PreAuthorize("hasAuthority('procurement:supplier:create')")
  public ApiResponse<SupplierResponse> updateSupplier(
      @PathVariable UUID id,
      @Valid @RequestBody CreateSupplierRequest request
  ) {
    return ApiResponse.ok(procurementService.updateSupplier(id, request));
  }

  @PostMapping("/suppliers/{id}/admission/review")
  @PreAuthorize("hasAuthority('procurement:supplier:admission')")
  public ApiResponse<SupplierResponse> reviewSupplierAdmission(
      @PathVariable UUID id,
      @Valid @RequestBody ReviewSupplierAdmissionRequest request
  ) {
    return ApiResponse.ok(procurementService.reviewSupplierAdmission(id, request));
  }

  @GetMapping("/cost-targets")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<ProcurementCostTargetOptionsResponse> listCostTargets() {
    return ApiResponse.ok(procurementService.listCostTargets());
  }

  @GetMapping("/cost-allocations")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<List<ProcurementCostAllocationResponse>> listCostAllocations() {
    return ApiResponse.ok(procurementService.listCostAllocations());
  }

  @GetMapping("/matching")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<List<ProcurementMatchingResponse>> matching() {
    return ApiResponse.ok(procurementService.matching());
  }

  @GetMapping("/requests")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<PageResponse<PurchaseRequestResponse>> listPurchaseRequests(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String approvalStatus,
      @RequestParam(required = false) String costType,
      @RequestParam(required = false) UUID projectId,
      @RequestParam(required = false) String search,
      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
  ) {
    PurchaseRequestStatus s = status != null ? PurchaseRequestStatus.valueOf(status) : null;
    ApprovalStatus a = approvalStatus != null ? ApprovalStatus.valueOf(approvalStatus) : null;
    ProcurementCostType c = costType != null ? ProcurementCostType.valueOf(costType) : null;
    return ApiResponse.ok(PageResponse.from(procurementService.listPurchaseRequests(s, a, c, search, pageable)));
  }

  @PostMapping("/requests")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<PurchaseRequestResponse> createPurchaseRequest(
      @Valid @RequestBody CreatePurchaseRequestRequest request
  ) {
    return ApiResponse.ok(procurementService.createPurchaseRequest(request));
  }

  @PostMapping("/requests/replenishment")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<ImportPurchaseRequestBatchResponse> createReplenishmentPurchaseRequests(
      @Valid @RequestBody CreateReplenishmentRequestRequest request
  ) {
    return ApiResponse.ok(procurementService.createReplenishmentPurchaseRequests(request));
  }

  @PostMapping("/requests/import")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<ImportPurchaseRequestBatchResponse> importPurchaseRequestBatch(
      @RequestPart("file") MultipartFile file,
      @RequestParam String batchName,
      @RequestParam ProcurementCostType costType,
      @RequestParam(required = false) UUID projectId,
      @RequestParam(required = false) UUID departmentId,
      @RequestParam(required = false) String sharedReason
  ) {
    return ApiResponse.ok(procurementService.importPurchaseRequestBatch(
        file, batchName, costType, projectId, departmentId, sharedReason));
  }

  @PostMapping("/requests/{id}/approval")
  @PreAuthorize("hasAuthority('procurement:request:approve') and @approvalFlowSecurity.canApprove('PURCHASE')")
  public ApiResponse<PurchaseRequestResponse> processRequestApproval(
      @PathVariable UUID id,
      @Valid @RequestBody ProcessPurchaseRequestApprovalRequest request
  ) {
    return ApiResponse.ok(procurementService.processRequestApproval(id, request));
  }

  @PostMapping("/request-batches/{batchId}/approval")
  @PreAuthorize("hasAuthority('procurement:request:approve') and @approvalFlowSecurity.canApprove('PURCHASE')")
  public ApiResponse<List<PurchaseRequestResponse>> processRequestBatchApproval(
      @PathVariable UUID batchId,
      @Valid @RequestBody ProcessPurchaseRequestApprovalRequest request
  ) {
    return ApiResponse.ok(procurementService.processRequestBatchApproval(batchId, request));
  }

  @PutMapping("/requests/{id}")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<PurchaseRequestResponse> updatePurchaseRequest(
      @PathVariable UUID id,
      @Valid @RequestBody CreatePurchaseRequestRequest request
  ) {
    return ApiResponse.ok(procurementService.updatePurchaseRequest(id, request));
  }

  @GetMapping("/orders")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<PageResponse<PurchaseOrderResponse>> listPurchaseOrders(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String costType,
      @RequestParam(required = false) UUID projectId,
      @RequestParam(required = false) String search,
      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
  ) {
    PurchaseOrderStatus s = status != null ? PurchaseOrderStatus.valueOf(status) : null;
    ProcurementCostType c = costType != null ? ProcurementCostType.valueOf(costType) : null;
    return ApiResponse.ok(PageResponse.from(procurementService.listPurchaseOrders(s, c, projectId, search, pageable)));
  }

  @GetMapping("/framework-agreements/quote")
  @PreAuthorize("hasAnyAuthority('procurement:purchase:create', 'procurement:view')")
  public ApiResponse<FrameworkAgreementQuoteResponse> quoteFrameworkAgreement(
      @RequestParam UUID supplierId, @RequestParam UUID partId
  ) {
    return ApiResponse.ok(procurementService.quoteFrameworkAgreement(supplierId, partId));
  }

  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<PurchaseOrderResponse> createPurchaseOrder(
      @Valid @RequestBody CreatePurchaseOrderRequest request
  ) {
    return ApiResponse.ok(procurementService.createPurchaseOrder(request));
  }

  @PostMapping("/orders/{id}/submit")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<PurchaseOrderResponse> submitPurchaseOrder(@PathVariable UUID id) {
    return ApiResponse.ok(procurementService.submitPurchaseOrder(id));
  }

  @PostMapping("/orders/{id}/approval")
  @PreAuthorize("hasAuthority('procurement:request:approve') and @approvalFlowSecurity.canApprove('PURCHASE')")
  public ApiResponse<PurchaseOrderResponse> approvePurchaseOrder(@PathVariable UUID id, @Valid @RequestBody ProcurementControlDtos.ApproveOrder request) {
    return ApiResponse.ok(procurementService.approvePurchaseOrder(id, ApprovalStatus.valueOf(request.decision()), request.approverName(), request.comment()));
  }

  @PostMapping("/orders/{id}/cancel")
  @PreAuthorize("hasAuthority('procurement:order:receive')")
  public ApiResponse<PurchaseOrderResponse> cancelPurchaseOrder(@PathVariable UUID id) {
    return ApiResponse.ok(procurementService.cancelPurchaseOrder(id));
  }

  @PostMapping("/orders/{id}/close")
  @PreAuthorize("hasAuthority('procurement:order:receive')")
  public ApiResponse<PurchaseOrderResponse> closePurchaseOrder(@PathVariable UUID id) {
    return ApiResponse.ok(procurementService.closePurchaseOrder(id));
  }

  @PostMapping("/orders/{id}/receipts")
  @PreAuthorize("hasAuthority('procurement:order:receive')")
  public ApiResponse<ReceivePurchaseOrderResult> receiveOrder(
      @PathVariable UUID id,
      @Valid @RequestBody ReceivePurchaseOrderRequest request
  ) {
    return ApiResponse.ok(procurementService.receiveOrder(id, request));
  }

  @GetMapping("/receipts")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<List<GoodsReceiptResponse>> listGoodsReceipts() {
    return ApiResponse.ok(procurementService.listGoodsReceipts());
  }

  @GetMapping("/payables")
  @PreAuthorize("hasAuthority('procurement:payable:view')")
  public ApiResponse<List<ProcurementPayableResponse>> listPayables() {
    return ApiResponse.ok(procurementService.listPayables());
  }

  @GetMapping("/payables/paged")
  @PreAuthorize("hasAuthority('procurement:payable:view')")
  public ApiResponse<PageResponse<ProcurementPayableResponse>> listPayables(
      @PageableDefault(size = 20) Pageable pageable,
      @RequestParam(required = false) PayableStatus status,
      @RequestParam(required = false) String keyword
  ) {
    return ApiResponse.ok(PageResponse.from(
        procurementService.listPayables(pageable, status, keyword)));
  }

  @PostMapping(value = "/payables/{id}/payment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAuthority('procurement:payable:view')")
  public ApiResponse<ProcurementPayableResponse> recordPayment(
      @PathVariable UUID id,
      @Valid @RequestPart("metadata") ProcurementControlDtos.RecordPaymentRequest request,
      @RequestPart(value = "file", required = false) MultipartFile file
  ) {
    return ApiResponse.ok(procurementService.recordPayment(id, request, file));
  }

  @GetMapping("/payables/{id}/receipt")
  @PreAuthorize("hasAuthority('procurement:payable:view')")
  public ResponseEntity<Resource> downloadPaymentReceipt(@PathVariable UUID id) {
    ProcurementPayableResponse payable = procurementService.findPayableResponse(id);
    if (payable.paymentReceiptFileName() == null) {
      throw new com.company.ops.api.common.exception.BusinessException("该应付单尚未上传付款回单");
    }
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(payable.paymentReceiptContentType() == null
            ? MediaType.APPLICATION_OCTET_STREAM_VALUE : payable.paymentReceiptContentType()))
        .header(HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(payable.paymentReceiptFileName(), StandardCharsets.UTF_8).build().toString())
        .body(procurementService.loadPaymentReceipt(id));
  }

  @PostMapping(value = "/orders/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<OrderDocumentResponse> uploadOrderDocument(
      @PathVariable UUID id,
      @RequestPart MultipartFile file,
      @RequestParam(required = false) String docType
  ) {
    return ApiResponse.ok(orderDocumentService.uploadOrderDocument(id, file, docType));
  }

  @GetMapping("/orders/{id}/documents")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<List<OrderDocumentResponse>> listOrderDocuments(@PathVariable UUID id) {
    return ApiResponse.ok(orderDocumentService.listOrderDocuments(id));
  }

  @GetMapping("/orders/{id}/documents/{docId}/download")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ResponseEntity<Resource> downloadOrderDocument(
      @PathVariable UUID id,
      @PathVariable UUID docId
  ) {
    OrderDocumentResponse metadata = orderDocumentService.listOrderDocuments(id).stream()
        .filter(item -> item.id().equals(docId))
        .findFirst()
        .orElseThrow(() -> new com.company.ops.api.common.exception.BusinessException("采购合同附件不存在"));
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(metadata.contentType() == null
            ? MediaType.APPLICATION_OCTET_STREAM_VALUE : metadata.contentType()))
        .header(HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(metadata.fileName(), StandardCharsets.UTF_8).build().toString())
        .body(orderDocumentService.loadOrderDocument(docId));
  }

  @DeleteMapping("/orders/{id}/documents/{docId}")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<Void> deleteOrderDocument(
      @PathVariable UUID id,
      @PathVariable UUID docId
  ) {
    orderDocumentService.deleteOrderDocument(docId);
    return ApiResponse.ok();
  }

  @GetMapping("/orders/{id}/shipments")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<List<ProcurementShipmentResponse>> listOrderShipments(
      @PathVariable UUID id
  ) {
    return ApiResponse.ok(orderDocumentService.listOrderShipments(id));
  }

  @PostMapping("/orders/{id}/shipments/{shipmentId}/confirm")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<ProcurementShipmentResponse> confirmOrderShipment(
      @PathVariable UUID id,
      @PathVariable UUID shipmentId,
      @Valid @RequestBody ConfirmShipmentRequest request
  ) {
    return ApiResponse.ok(orderDocumentService.confirmShipment(id, shipmentId, request));
  }

  // ---------- 订单变更单 ----------

  @GetMapping("/orders/{id}/changes")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ApiResponse<List<OrderChangeResponse>> listOrderChanges(@PathVariable UUID id) {
    return ApiResponse.ok(changeService.listChanges(id));
  }

  @PostMapping("/orders/{id}/changes")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<OrderChangeResponse> createOrderChange(
      @PathVariable UUID id,
      @Valid @RequestBody CreateOrderChangeRequest request
  ) {
    return ApiResponse.ok(changeService.createChange(id, request));
  }

  @PostMapping("/order-changes/{id}/decision")
  @PreAuthorize("hasAuthority('procurement:request:approve')")
  public ApiResponse<OrderChangeResponse> decideOrderChange(
      @PathVariable UUID id,
      @Valid @RequestBody DecideOrderChangeRequest request
  ) {
    return ApiResponse.ok(changeService.decideChange(id, request));
  }

  // ---------- 列表导出 ----------

  @GetMapping("/requests/export")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ResponseEntity<byte[]> exportRequests() {
    return excel(exportService.exportRequests(), "purchase-requests.xlsx");
  }

  @GetMapping("/inquiries/export")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ResponseEntity<byte[]> exportInquiries() {
    return excel(exportService.exportInquiries(), "inquiries.xlsx");
  }

  @GetMapping("/orders/export")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ResponseEntity<byte[]> exportOrders() {
    return excel(exportService.exportOrders(), "purchase-orders.xlsx");
  }

  @GetMapping("/suppliers/export")
  @PreAuthorize("hasAuthority('procurement:view')")
  public ResponseEntity<byte[]> exportSuppliers() {
    return excel(exportService.exportSuppliers(), "suppliers.xlsx");
  }

  private ResponseEntity<byte[]> excel(byte[] bytes, String filename) {
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .header(HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString())
        .body(bytes);
  }
}
