package com.company.ops.api.modules.procurement.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ledger.domain.AccountingVoucher;
import com.company.ops.api.modules.ledger.dto.LedgerDtos.PostingLine;
import com.company.ops.api.modules.ledger.service.LedgerService;
import com.company.ops.api.modules.procurement.domain.GoodsReceipt;
import com.company.ops.api.modules.procurement.domain.PurchaseAccrual;
import com.company.ops.api.modules.procurement.domain.PurchaseOrder;
import com.company.ops.api.modules.procurement.domain.SupplierInvoice;
import com.company.ops.api.modules.procurement.dto.PurchaseAccrualDtos.AccrualSummary;
import com.company.ops.api.modules.procurement.dto.PurchaseAccrualDtos.AccrualView;
import com.company.ops.api.modules.procurement.repository.GoodsReceiptRepository;
import com.company.ops.api.modules.procurement.repository.PurchaseAccrualRepository;
import com.company.ops.api.modules.procurement.repository.PurchaseOrderRepository;
import com.company.ops.api.modules.procurement.repository.SupplierInvoiceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 采购暂估（GR/IR）：月末对“已质检合格、尚未收到发票”的到货按不含税金额计提暂估，
 * 发票审核通过时按到货单冲回，避免月末存货与应付账款少计。
 */
@Service
public class PurchaseAccrualService {
  private static final List<String> INSPECTED_STATUSES = List.of("PASSED", "PARTIAL");
  private static final String ACCOUNT_INVENTORY = "1405";
  private static final String ACCOUNT_ACCRUED_PAYABLE = "2201";

  private final GoodsReceiptRepository receipts;
  private final SupplierInvoiceRepository invoices;
  private final PurchaseOrderRepository orders;
  private final PurchaseAccrualRepository accruals;
  private final LedgerService ledger;

  public PurchaseAccrualService(
      GoodsReceiptRepository receipts,
      SupplierInvoiceRepository invoices,
      PurchaseOrderRepository orders,
      PurchaseAccrualRepository accruals,
      LedgerService ledger) {
    this.receipts = receipts;
    this.invoices = invoices;
    this.orders = orders;
    this.accruals = accruals;
    this.ledger = ledger;
  }

  @Transactional(readOnly = true)
  public List<AccrualView> preview(int year, int month) {
    requireValidPeriod(year, month);
    String period = period(year, month);
    Map<UUID, PurchaseAccrual> existing = accruals.findByPeriodOrderByCreatedAtAsc(period).stream()
        .collect(Collectors.toMap(PurchaseAccrual::getReceiptId, Function.identity(), (left, right) -> left));
    List<AccrualView> result = new ArrayList<>();
    for (GoodsReceipt receipt : eligibleReceipts(year, month)) {
      PurchaseAccrual accrual = existing.get(receipt.getId());
      Amounts amounts = amounts(receipt);
      if (amounts.gross().signum() <= 0 && accrual == null) {
        continue;
      }
      PurchaseOrder order = orders.findById(receipt.getOrderId()).orElse(null);
      result.add(new AccrualView(
          receipt.getId(),
          receipt.getCode(),
          receipt.getOrderId(),
          order == null ? null : order.getCode(),
          order == null ? null : order.getSupplierId(),
          receipt.getPartId(),
          receipt.getQualifiedQty(),
          amounts.quantity(),
          amounts.gross(),
          accrual == null ? amounts.net() : accrual.getAmount(),
          accrual == null ? "PENDING" : accrual.getStatus(),
          accrual == null ? null : accrual.getId(),
          accrual == null ? null : accrual.getVoucherId()));
    }
    return result;
  }

  @Transactional
  public AccrualSummary post(int year, int month) {
    requireValidPeriod(year, month);
    String period = period(year, month);
    int created = 0;
    int skipped = 0;
    int reversed = 0;
    BigDecimal total = BigDecimal.ZERO;
    for (GoodsReceipt receipt : eligibleReceipts(year, month)) {
      if (accruals.existsByPeriodAndReceiptId(period, receipt.getId())) {
        skipped++;
        continue;
      }
      // amounts() 已按已审核发票金额扣减；部分开票时只对未开票部分暂估
      Amounts amounts = amounts(receipt);
      if (amounts.net().signum() <= 0) {
        skipped++;
        continue;
      }
      PurchaseOrder order = orders.findById(receipt.getOrderId()).orElse(null);
      PurchaseAccrual accrual = new PurchaseAccrual();
      accrual.setPeriod(period);
      accrual.setReceiptId(receipt.getId());
      accrual.setOrderId(receipt.getOrderId());
      accrual.setSupplierId(order == null ? null : order.getSupplierId());
      accrual.setPartId(receipt.getPartId());
      accrual.setQuantity(amounts.quantity());
      accrual.setUnitPrice(amounts.unitPrice());
      accrual.setAmount(amounts.net());
      accrual.setStatus("ACCRUED");
      AccountingVoucher voucher = ledger.post("PURCHASE_ACCRUAL", "ACC-" + period + "-" + receipt.getCode(),
          receipt.getReceivedDate(), "采购暂估入库 " + receipt.getCode(), List.of(
              new PostingLine(ACCOUNT_INVENTORY, "库存商品", amounts.net(), BigDecimal.ZERO, receipt.getCode()),
              new PostingLine(ACCOUNT_ACCRUED_PAYABLE, "应付账款-暂估", BigDecimal.ZERO, amounts.net(), receipt.getCode())));
      accrual.setVoucherId(voucher.getId());
      accruals.save(accrual);
      created++;
      total = total.add(amounts.net());
    }
    for (PurchaseAccrual accrual : accruals.findByPeriodAndStatus(period, "REVERSED")) {
      reversed++;
    }
    return new AccrualSummary(period, created, skipped, reversed, total);
  }

  /** 月末暂估在次月初统一红字冲回；已开发票部分会在发票审核时单独冲回。 */
  @Transactional
  public AccrualSummary reverse(int year, int month) {
    requireValidPeriod(year, month);
    String period = period(year, month);
    LocalDate reversalDate = LocalDate.of(year, month, 1).plusMonths(1);
    int reversed = 0;
    BigDecimal total = BigDecimal.ZERO;
    for (PurchaseAccrual accrual : accruals.findByPeriodAndStatus(period, "ACCRUED")) {
      reverseOne(accrual, reversalDate, "次月冲回暂估");
      reversed++;
      total = total.add(accrual.getAmount());
    }
    return new AccrualSummary(period, 0, 0, reversed, total);
  }

  /** 发票审核通过后，按发票净额冲回对应暂估；部分开票只冲回已开票部分。 */
  @Transactional
  public void reverseForInvoice(SupplierInvoice invoice) {
    if (invoice == null || invoice.getReceiptId() == null) {
      return;
    }
    PurchaseAccrual accrual = accruals
        .findFirstByReceiptIdAndStatus(invoice.getReceiptId(), "ACCRUED").orElse(null);
    if (accrual == null) {
      return;
    }
    BigDecimal remaining = value(accrual.getAmount());
    BigDecimal part = invoiceNet(invoice).min(remaining).setScale(2, RoundingMode.HALF_UP);
    if (part.signum() <= 0) {
      return;
    }
    String reason = "发票 " + invoice.getInvoiceNo() + " 审核通过，冲回暂估";
    AccountingVoucher voucher = ledger.post("PURCHASE_ACCRUAL_REVERSAL",
        "ACC-REV-" + accrual.getId() + "-" + invoice.getId(), invoice.getInvoiceDate(),
        reason + " " + accrual.getPeriod(), List.of(
            new PostingLine(ACCOUNT_ACCRUED_PAYABLE, "应付账款-暂估", part, BigDecimal.ZERO, reason),
            new PostingLine(ACCOUNT_INVENTORY, "库存商品", BigDecimal.ZERO, part, reason)));
    if (part.compareTo(remaining) >= 0) {
      accrual.setStatus("REVERSED");
      accrual.setReversalVoucherId(voucher.getId());
      accrual.setReversedAt(OffsetDateTime.now());
    } else {
      BigDecimal left = remaining.subtract(part);
      BigDecimal quantity = value(accrual.getQuantity());
      if (quantity.signum() > 0 && remaining.signum() > 0) {
        accrual.setQuantity(quantity.multiply(left).divide(remaining, 4, RoundingMode.HALF_UP));
      }
      accrual.setAmount(left);
    }
    accruals.save(accrual);
  }

  private BigDecimal invoiceNet(SupplierInvoice invoice) {
    BigDecimal rate = value(invoice.getTaxRate());
    return value(invoice.getAmount())
        .divide(BigDecimal.ONE.add(rate.movePointLeft(2)), 2, RoundingMode.HALF_UP);
  }

  @Transactional(readOnly = true)
  public long pendingCount(int year, int month) {
    return preview(year, month).stream().filter(item -> "PENDING".equals(item.status())).count();
  }

  private void reverseOne(PurchaseAccrual accrual, LocalDate date, String reason) {
    AccountingVoucher voucher = ledger.post("PURCHASE_ACCRUAL_REVERSAL", "ACC-REV-" + accrual.getId(),
        date, reason + " " + accrual.getPeriod(), List.of(
            new PostingLine(ACCOUNT_ACCRUED_PAYABLE, "应付账款-暂估", accrual.getAmount(), BigDecimal.ZERO, reason),
            new PostingLine(ACCOUNT_INVENTORY, "库存商品", BigDecimal.ZERO, accrual.getAmount(), reason)));
    accrual.setStatus("REVERSED");
    accrual.setReversalVoucherId(voucher.getId());
    accrual.setReversedAt(OffsetDateTime.now());
    accruals.save(accrual);
  }

  private List<GoodsReceipt> eligibleReceipts(int year, int month) {
    LocalDate start = LocalDate.of(year, month, 1);
    LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
    return receipts.findByInspectionStatusInAndReceivedDateBetween(INSPECTED_STATUSES, start, end);
  }

  private Amounts amounts(GoodsReceipt receipt) {
    BigDecimal grossTotal = value(receipt.getAmount());
    if (grossTotal.signum() <= 0) {
      return new Amounts(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }
    BigDecimal invoiced = value(invoices.sumApprovedAmountByReceipt(receipt.getId()));
    BigDecimal uninvoicedGross = grossTotal.subtract(invoiced).max(BigDecimal.ZERO);
    BigDecimal qualified = value(receipt.getQualifiedQty());
    BigDecimal ratio = uninvoicedGross.divide(grossTotal, 8, RoundingMode.HALF_UP);
    BigDecimal quantity = qualified.multiply(ratio).setScale(4, RoundingMode.HALF_UP);
    BigDecimal taxRate = value(receipt.getTaxRate());
    BigDecimal divisor = BigDecimal.ONE.add(taxRate.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
    BigDecimal net = uninvoicedGross.divide(divisor, 2, RoundingMode.HALF_UP);
    BigDecimal unitPrice = quantity.signum() == 0 ? BigDecimal.ZERO
        : net.divide(quantity, 4, RoundingMode.HALF_UP);
    return new Amounts(quantity, uninvoicedGross, net, unitPrice);
  }

  private static BigDecimal value(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  private static void requireValidPeriod(int year, int month) {
    if (year < 2000 || year > 2100 || month < 1 || month > 12) {
      throw new BusinessException("会计期间不合法");
    }
  }

  private static String period(int year, int month) {
    return year + "-" + String.format("%02d", month);
  }

  private record Amounts(BigDecimal quantity, BigDecimal gross, BigDecimal net, BigDecimal unitPrice) {}
}
