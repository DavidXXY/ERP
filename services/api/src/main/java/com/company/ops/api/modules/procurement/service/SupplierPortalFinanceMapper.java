package com.company.ops.api.modules.procurement.service;

import com.company.ops.api.modules.procurement.domain.ProcurementPayable;
import com.company.ops.api.modules.procurement.domain.PurchaseOrder;
import com.company.ops.api.modules.procurement.domain.SupplierInvoice;
import com.company.ops.api.modules.procurement.domain.SupplierInvoiceSubmission;
import com.company.ops.api.modules.procurement.dto.SupplierPortalDtos.InvoiceSubmissionResponse;
import com.company.ops.api.modules.procurement.repository.PurchaseOrderRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
/** Read-model mapping for the supplier portal finance screens. */
public class SupplierPortalFinanceMapper {

  private final PurchaseOrderRepository orders;

  public SupplierPortalFinanceMapper(PurchaseOrderRepository orders) {
    this.orders = orders;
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
}
