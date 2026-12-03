package com.company.ops.api.modules.procurement.service;

import com.company.ops.api.modules.procurement.domain.GoodsReceipt;
import com.company.ops.api.modules.procurement.domain.ProcurementContract;
import com.company.ops.api.modules.procurement.domain.ProcurementOrderDocument;
import com.company.ops.api.modules.procurement.domain.ProcurementPayable;
import com.company.ops.api.modules.procurement.domain.ProcurementShipment;
import com.company.ops.api.modules.procurement.domain.PurchaseOrderChange;
import com.company.ops.api.modules.procurement.domain.PurchaseOrder;
import com.company.ops.api.modules.procurement.domain.SupplierInvoice;
import com.company.ops.api.modules.procurement.domain.SupplierChangeRequest;
import com.company.ops.api.modules.procurement.domain.SupplierInvoiceSubmission;
import com.company.ops.api.modules.procurement.dto.SupplierPortalDtos.InvoiceSubmissionResponse;
import com.company.ops.api.modules.procurement.dto.SupplierPortalDtos.PortalChangeRequestResponse;
import com.company.ops.api.modules.procurement.dto.ProcurementShipmentResponse;
import com.company.ops.api.modules.procurement.repository.ProcurementOrderDocumentRepository;
import com.company.ops.api.modules.procurement.repository.PurchaseOrderRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
/** Read-model mapping for the supplier portal finance screens. */
public class SupplierPortalViewMapper {

  private final PurchaseOrderRepository orders;
  private final ProcurementOrderDocumentRepository orderDocuments;

  public SupplierPortalViewMapper(
      PurchaseOrderRepository orders, ProcurementOrderDocumentRepository orderDocuments) {
    this.orders = orders;
    this.orderDocuments = orderDocuments;
  }

  public Map<String, Object> invoiceView(SupplierInvoice invoice) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", invoice.getId());
    view.put("code", invoice.getCode());
    view.put("invoiceNo", invoice.getInvoiceNo());
    view.put("orderCode", orderCode(invoice.getOrderId()));
    view.put("amount", invoice.getAmount());
    view.put("taxRate", invoice.getTaxRate());
    view.put("invoiceDate", invoice.getInvoiceDate());
    view.put("status", invoice.getStatus());
    view.put("approvalStatus", invoice.getApprovalStatus());
    view.put("verificationStatus", invoice.getVerificationStatus());
    view.put("matchStatus", invoice.getMatchStatus());
    view.put("matchedAmount", invoice.getMatchedAmount());
    view.put("differenceAmount", invoice.getDifferenceAmount());
    view.put("remark", invoice.getRemark());
    view.put("createdAt", invoice.getCreatedAt());
    return view;
  }

  public Map<String, Object> payableView(ProcurementPayable payable) {
    Map<String, Object> view = new LinkedHashMap<>();
    BigDecimal adjusted = value(payable.getAdjustedAmount());
    BigDecimal effective = value(payable.getAmount()).subtract(adjusted);
    BigDecimal paid = value(payable.getPaidAmount());
    view.put("id", payable.getId());
    view.put("code", payable.getCode());
    view.put("orderCode", orderCode(payable.getOrderId()));
    view.put("amount", payable.getAmount());
    view.put("adjustedAmount", adjusted);
    view.put("effectiveAmount", effective);
    view.put("taxRate", payable.getTaxRate());
    view.put("paidAmount", paid);
    view.put("outstandingAmount", effective.subtract(paid).max(BigDecimal.ZERO));
    view.put("refundAmount", paid.subtract(effective).max(BigDecimal.ZERO));
    view.put("dueDate", payable.getDueDate());
    view.put("status", payable.getStatus() == null ? null : payable.getStatus().name());
    view.put("paidAt", payable.getPaidAt());
    view.put("paymentNote", payable.getPaymentNote());
    view.put("paymentReceiptFileName", payable.getPaymentReceiptFileName());
    view.put("paymentReceiptContentType", payable.getPaymentReceiptContentType());
    view.put("paymentReceiptSizeBytes", payable.getPaymentReceiptSizeBytes());
    view.put("paymentReceiptUploadedBy", payable.getPaymentReceiptUploadedBy());
    view.put("paymentReceiptUploadedAt", payable.getPaymentReceiptUploadedAt());
    view.put("createdAt", payable.getCreatedAt());
    return view;
  }

  public InvoiceSubmissionResponse invoiceSubmissionView(
      SupplierInvoiceSubmission item, String orderCode, String supplierName) {
    return new InvoiceSubmissionResponse(
        item.getId(), item.getOrderId(), orderCode, supplierName,
        item.getInvoiceNo(), item.getAmount(), item.getTaxRate(),
        item.getInvoiceDate(), item.getRemark(), item.getFileName(),
        item.getContentType(), item.getSizeBytes(), item.getStatus(),
        item.getReviewComment(), item.getReviewedBy(), item.getReviewedAt(),
        item.getCreatedAt());
  }

  public String orderCode(UUID orderId) {
    if (orderId == null) {
      return null;
    }
    return orders.findById(orderId).map(PurchaseOrder::getCode).orElse(null);
  }

  private static BigDecimal value(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  public Map<String, Object> orderView(PurchaseOrder order) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", order.getId());
    view.put("code", order.getCode());
    view.put("partName", order.getPartName());
    view.put("orderedQty", order.getOrderedQty());
    view.put("receivedQty", order.getReceivedQty());
    view.put("unitPrice", order.getUnitPrice());
    view.put("taxRate", order.getTaxRate());
    view.put("orderAmount", order.getOrderAmount());
    BigDecimal materialAmount = value(order.getOrderedQty()).multiply(value(order.getUnitPrice()));
    BigDecimal remainingQty = value(order.getOrderedQty()).subtract(value(order.getReceivedQty()));
    view.put("materialAmount", materialAmount);
    view.put("remainingQty", remainingQty);
    view.put("remainingAmount", remainingQty.multiply(value(order.getUnitPrice())));
    view.put("currency", order.getCurrency());
    view.put("freightAmount", order.getFreightAmount());
    view.put("status", order.getStatus() == null ? null : order.getStatus().name());
    view.put("approvalStatus", order.getApprovalStatus() == null ? null : order.getApprovalStatus().name());
    view.put("approvalComment", order.getApprovalComment());
    view.put("approverName", order.getApproverName());
    view.put("approvedAt", order.getApprovedAt());
    view.put("expectedDeliveryDate",
        order.getExpectedDeliveryDate() == null ? "" : order.getExpectedDeliveryDate().toString());
    view.put("costTargetName", order.getCostTargetName());
    view.put("sourceReason", order.getSourceReason());
    view.put("responsibleName", order.getResponsibleName());
    view.put("submittedAt", order.getSubmittedAt());
    view.put("closedAt", order.getClosedAt());
    view.put("createdAt", order.getCreatedAt());
    return view;
  }

  public Map<String, Object> receiptView(GoodsReceipt receipt) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", receipt.getId());
    view.put("code", receipt.getCode());
    view.put("quantity", receipt.getQuantity());
    view.put("unitPrice", receipt.getUnitPrice());
    view.put("taxRate", receipt.getTaxRate());
    view.put("amount", receipt.getAmount());
    view.put("receivedDate", receipt.getReceivedDate());
    view.put("deliveryNo", receipt.getDeliveryNo());
    view.put("carrier", receipt.getCarrier());
    view.put("receiverName", receipt.getReceiverName());
    view.put("inspectionStatus", receipt.getInspectionStatus());
    view.put("qualifiedQty", receipt.getQualifiedQty());
    view.put("rejectedQty", receipt.getRejectedQty());
    view.put("inspectorName", receipt.getInspectorName());
    view.put("inspectionComment", receipt.getInspectionComment());
    view.put("inspectedAt", receipt.getInspectedAt());
    view.put("appealStatus", receipt.getAppealStatus());
    view.put("appealReason", receipt.getAppealReason());
    view.put("appealedAt", receipt.getAppealedAt());
    view.put("appealResolution", receipt.getAppealResolution());
    view.put("appealReviewComment", receipt.getAppealReviewComment());
    view.put("appealReviewedBy", receipt.getAppealReviewedBy());
    view.put("appealReviewedAt", receipt.getAppealReviewedAt());
    return view;
  }

  public Map<String, Object> orderChangeView(PurchaseOrderChange change) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", change.getId());
    view.put("changeNo", change.getChangeNo());
    view.put("changeType", change.getChangeType());
    view.put("quantityBefore", change.getQuantityBefore());
    view.put("quantityAfter", change.getQuantityAfter());
    view.put("unitPriceBefore", change.getUnitPriceBefore());
    view.put("unitPriceAfter", change.getUnitPriceAfter());
    view.put("expectedDateBefore", change.getExpectedDateBefore());
    view.put("expectedDateAfter", change.getExpectedDateAfter());
    view.put("reason", change.getReason());
    view.put("status", change.getStatus());
    view.put("createdByName", change.getCreatedByName());
    view.put("decidedByName", change.getDecidedByName());
    view.put("decisionComment", change.getDecisionComment());
    view.put("supplierResponse", change.getSupplierResponse());
    view.put("supplierComment", change.getSupplierComment());
    view.put("supplierRespondedAt", change.getSupplierRespondedAt());
    view.put("createdAt", change.getCreatedAt());
    return view;
  }

  public ProcurementShipmentResponse shipmentView(ProcurementShipment item, String orderCode) {
    return new ProcurementShipmentResponse(
        item.getId(), item.getOrderId(), orderCode, item.getSupplierId(), null,
        item.getDeliveryNo(), item.getCarrier(), item.getExpectedArrival(),
        item.getRemark(), item.getStatus(), null, item.getCreatedAt(),
        item.getReviewComment(), item.getReviewedBy(), item.getReviewedAt());
  }

  public Map<String, Object> contractView(ProcurementContract contract) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", contract.getId());
    view.put("contractNo", contract.getContractNo());
    view.put("name", contract.getName());
    view.put("amount", contract.getAmount());
    view.put("currency", contract.getCurrency());
    view.put("status", contract.getStatus());
    view.put("approvalStatus", contract.getApprovalStatus());
    view.put("startDate", contract.getStartDate() == null ? "" : contract.getStartDate().toString());
    view.put("endDate", contract.getEndDate() == null ? "" : contract.getEndDate().toString());
    view.put("paymentTerms", contract.getPaymentTerms());
    view.put("sourceType", contract.getSourceType());
    view.put("remark", contract.getRemark());
    view.put("orderId", contract.getOrderId());
    view.put("acknowledged", contract.getAcknowledgedAt() != null);
    view.put("acknowledgedAt", contract.getAcknowledgedAt());
    view.put("acknowledgedByName", contract.getAcknowledgedByName());
    view.put("documents", contract.getOrderId() == null ? List.of()
        : orderDocuments.findByOrderIdOrderByCreatedAtDesc(contract.getOrderId()).stream()
            .map(this::orderDocumentView).toList());
    return view;
  }

  public Map<String, Object> orderDocumentView(ProcurementOrderDocument document) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", document.getId());
    view.put("fileName", document.getFileName());
    view.put("contentType", document.getContentType());
    view.put("sizeBytes", document.getSizeBytes());
    view.put("uploadedBy", document.getUploadedBy());
    view.put("uploadedAt", document.getUploadedAt());
    return view;
  }

  public PortalChangeRequestResponse changeView(SupplierChangeRequest item) {
    return new PortalChangeRequestResponse(item.getId(), item.getChangeType(),
        item.getProposedName(), item.getProposedCreditCode(), item.getProposedBankName(),
        item.getProposedBankAccount(), item.getProposedSettlementTerms(), item.getReason(),
        item.getStatus(), item.getRequestedByName(), item.getReviewedByName(),
        item.getReviewComment(), item.getReviewedAt(), item.getCreatedAt());
  }
}
