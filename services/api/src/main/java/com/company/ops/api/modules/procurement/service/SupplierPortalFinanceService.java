package com.company.ops.api.modules.procurement.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.procurement.domain.*;
import com.company.ops.api.modules.procurement.dto.SupplierPortalDtos.InvoiceSubmissionResponse;
import com.company.ops.api.modules.procurement.repository.*;
import com.company.ops.api.common.storage.FileStorageService;
import com.company.ops.api.modules.procurement.security.SupplierPortalPrincipal;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.Resource;

public class SupplierPortalFinanceService {
  private final SupplierPortalAccountRepository accounts;
  private final SupplierRepository suppliers;
  private final SupplierInvoiceRepository invoices;
  private final ProcurementPayableRepository payables;
  private final SupplierInvoiceSubmissionRepository invoiceSubmissions;
  private final PurchaseOrderRepository orders;
  private final FileStorageService storage;
  private final SupplierPortalViewMapper viewMapper;

  public SupplierPortalFinanceService(
      SupplierPortalAccountRepository accounts,
      SupplierRepository suppliers,
      SupplierInvoiceRepository invoices,
      ProcurementPayableRepository payables,
      SupplierInvoiceSubmissionRepository invoiceSubmissions,
      PurchaseOrderRepository orders,
      FileStorageService storage,
      SupplierPortalViewMapper viewMapper
  ) {
    this.accounts = accounts;
    this.suppliers = suppliers;
    this.invoices = invoices;
    this.payables = payables;
    this.invoiceSubmissions = invoiceSubmissions;
    this.orders = orders;
    this.storage = storage;
    this.viewMapper = viewMapper;
  }

  public List<Map<String, Object>> listMyInvoices(SupplierPortalPrincipal principal) {
    return invoices.findBySupplierIdOrderByCreatedAtDesc(principal.supplierId()).stream()
        .map(viewMapper::invoiceView).toList();
  }
  public List<Map<String, Object>> listMyPayables(SupplierPortalPrincipal principal) {
    return payables.findBySupplierIdOrderByCreatedAtDesc(principal.supplierId()).stream()
        .map(viewMapper::payableView).toList();
  }
  public Resource loadPaymentReceipt(SupplierPortalPrincipal principal, UUID payableId) {
    requireActiveSupplier(principal);
    ProcurementPayable payable = payables.findById(payableId)
        .orElseThrow(() -> new BusinessException("应付单不存在"));
    if (!payable.getSupplierId().equals(principal.supplierId())) {
      throw new BusinessException("无权访问该付款回单");
    }
    if (payable.getPaymentReceiptObjectKey() == null) {
      throw new BusinessException("该应付单尚未上传付款回单");
    }
    return storage.loadInNamespace("payment-receipts", payable.getPaymentReceiptObjectKey());
  }
  public Map<String, Object> financeSummary(SupplierPortalPrincipal principal) {
    UUID supplierId = principal.supplierId();
    SupplierInvoiceRepository.InvoiceSupplierTotals invoiceTotals =
        invoices.aggregateBySupplier(supplierId);
    ProcurementPayableRepository.PayableSupplierTotals payableTotals =
        payables.aggregateBySupplier(supplierId, LocalDate.now(),
            PayableStatus.PAID, PayableStatus.CANCELLED);
    List<SupplierInvoice> myInvoices = invoices.findBySupplierIdOrderByCreatedAtDesc(supplierId);
    BigDecimal payableAmount = payableTotals.getPayableAmount();
    BigDecimal paidAmount = payableTotals.getPaidAmount();
    BigDecimal approvedAmount = myInvoices.stream()
        .filter(invoice -> "APPROVED".equals(invoice.getApprovalStatus()))
        .map(SupplierInvoice::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal differenceAmount = myInvoices.stream()
        .filter(invoice -> "MISMATCH".equals(invoice.getMatchStatus()))
        .map(invoice -> value(invoice.getDifferenceAmount()))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("invoiceCount", invoiceTotals.getInvoiceCount());
    view.put("invoiceAmount", invoiceTotals.getInvoiceAmount());
    view.put("invoiceApprovedAmount", approvedAmount);
    view.put("invoiceDifferenceAmount", differenceAmount);
    view.put("pendingInvoiceApprovals", myInvoices.stream()
        .filter(invoice -> "PENDING".equals(invoice.getApprovalStatus())).count());
    view.put("matchedInvoiceCount", myInvoices.stream()
        .filter(invoice -> "MATCHED".equals(invoice.getMatchStatus())).count());
    view.put("payableCount", payableTotals.getPayableCount());
    view.put("payableAmount", payableAmount);
    view.put("paidAmount", paidAmount);
    view.put("outstandingAmount", payableAmount.subtract(paidAmount));
    view.put("overdueAmount", payableTotals.getOverdueAmount());
    return view;
  }
  public byte[] exportFinanceExcel(SupplierPortalPrincipal principal) {
    UUID supplierId = principal.supplierId();
    try (Workbook workbook = new XSSFWorkbook()) {
      Map<String, Object> summary = financeSummary(principal);
      Sheet summarySheet = workbook.createSheet("对账汇总");
      String[] summaryHeaders = {"累计开票", "已审批开票", "发票差异", "待审批发票数", "已匹配发票数",
          "应付总额", "已付金额", "待付金额", "逾期未付"};
      SupplierPortalExcelSupport.headerRow(summarySheet, summaryHeaders);
      Row summaryRow = summarySheet.createRow(1);
      int sc = 0;
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("invoiceAmount"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("invoiceApprovedAmount"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("invoiceDifferenceAmount"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("pendingInvoiceApprovals"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("matchedInvoiceCount"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("payableAmount"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("paidAmount"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("outstandingAmount"));
      SupplierPortalExcelSupport.cell(summaryRow, sc++, summary.get("overdueAmount"));
      SupplierPortalExcelSupport.autoSize(summarySheet, summaryHeaders.length);

      Sheet invoiceSheet = workbook.createSheet("发票记录");
      String[] invoiceHeaders = {"发票号", "订单", "开票日期", "金额", "状态", "核验", "审批", "匹配",
          "已匹配金额", "差异金额", "备注", "创建时间"};
      SupplierPortalExcelSupport.headerRow(invoiceSheet, invoiceHeaders);
      int rowIndex = 1;
      for (Map<String, Object> invoice : listMyInvoices(principal)) {
        Row row = invoiceSheet.createRow(rowIndex++);
        int c = 0;
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("invoiceNo"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("orderCode"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("invoiceDate"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("amount"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("status"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("verificationStatus"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("approvalStatus"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("matchStatus"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("matchedAmount"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("differenceAmount"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("remark"));
        SupplierPortalExcelSupport.cell(row, c++, invoice.get("createdAt"));
      }
      SupplierPortalExcelSupport.autoSize(invoiceSheet, invoiceHeaders.length);

      Sheet payableSheet = workbook.createSheet("应付与付款");
      String[] payableHeaders = {"应付单号", "订单", "应付金额", "冲减金额", "实际应付",
          "已付金额", "待付金额", "待退金额", "到期日", "是否逾期", "付款日期", "付款说明",
          "回单文件", "状态", "创建时间"};
      SupplierPortalExcelSupport.headerRow(payableSheet, payableHeaders);
      rowIndex = 1;
      LocalDate today = LocalDate.now();
      for (Map<String, Object> payable : listMyPayables(principal)) {
        Row row = payableSheet.createRow(rowIndex++);
        int c = 0;
        SupplierPortalExcelSupport.cell(row, c++, payable.get("code"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("orderCode"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("amount"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("adjustedAmount"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("effectiveAmount"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("paidAmount"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("outstandingAmount"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("refundAmount"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("dueDate"));
        BigDecimal outstanding = (BigDecimal) payable.get("outstandingAmount");
        LocalDate dueDate = (LocalDate) payable.get("dueDate");
        boolean overdue = outstanding != null && outstanding.signum() > 0
            && dueDate != null && dueDate.isBefore(today);
        SupplierPortalExcelSupport.cell(row, c++, overdue ? "是" : "否");
        SupplierPortalExcelSupport.cell(row, c++, payable.get("paidAt"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("paymentNote"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("paymentReceiptFileName"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("status"));
        SupplierPortalExcelSupport.cell(row, c++, payable.get("createdAt"));
      }
      SupplierPortalExcelSupport.autoSize(payableSheet, payableHeaders.length);

      Sheet submissionSheet = workbook.createSheet("开票资料");
      String[] submissionHeaders = {"发票号", "订单", "金额", "税率%", "开票日期", "状态",
          "审核意见", "附件", "提交时间"};
      SupplierPortalExcelSupport.headerRow(submissionSheet, submissionHeaders);
      rowIndex = 1;
      for (SupplierInvoiceSubmission submission
          : invoiceSubmissions.findBySupplierIdOrderByCreatedAtDesc(supplierId)) {
        InvoiceSubmissionResponse view = viewMapper.invoiceSubmissionView(
            submission, orderCode(submission.getOrderId()), null);
        Row row = submissionSheet.createRow(rowIndex++);
        int c = 0;
        SupplierPortalExcelSupport.cell(row, c++, view.invoiceNo());
        SupplierPortalExcelSupport.cell(row, c++, view.orderCode());
        SupplierPortalExcelSupport.cell(row, c++, view.amount());
        SupplierPortalExcelSupport.cell(row, c++, view.taxRate());
        SupplierPortalExcelSupport.cell(row, c++, view.invoiceDate());
        SupplierPortalExcelSupport.cell(row, c++, view.status());
        SupplierPortalExcelSupport.cell(row, c++, view.reviewComment());
        SupplierPortalExcelSupport.cell(row, c++, view.fileName());
        SupplierPortalExcelSupport.cell(row, c++, view.createdAt());
      }
      SupplierPortalExcelSupport.autoSize(submissionSheet, submissionHeaders.length);
      return SupplierPortalExcelSupport.toBytes(workbook);
    } catch (RuntimeException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new BusinessException("生成对账 Excel 失败");
    }
  }

  private String orderCode(UUID orderId) {
    if (orderId == null) return null;
    return orders.findById(orderId).map(PurchaseOrder::getCode).orElse(null);
  }

  private static BigDecimal value(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  private Supplier requireActiveSupplier(SupplierPortalPrincipal principal) {
    SupplierPortalAccount account = accounts.findById(principal.accountId())
        .orElseThrow(() -> new BusinessException("供应商门户账号不存在"));
    if (!"ACTIVE".equals(account.getStatus())) throw new BusinessException("门户账号仍在等待内部审核");
    if (account.isMustChangePassword()) throw new BusinessException("请先修改临时密码");
    Supplier supplier = suppliers.findById(principal.supplierId())
        .orElseThrow(() -> new BusinessException("供应商不存在"));
    if (!"APPROVED".equals(supplier.getAdmissionStatus())) throw new BusinessException("供应商尚未通过准入审批");
    if (supplier.getRiskStatus() == SupplierRiskStatus.BLOCKED) throw new BusinessException("供应商已冻结，不能报价");
    return supplier;
  }
}
