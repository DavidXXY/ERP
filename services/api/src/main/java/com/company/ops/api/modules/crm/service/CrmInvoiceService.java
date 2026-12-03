package com.company.ops.api.modules.crm.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.crm.domain.InvoiceRequestStatus;
import com.company.ops.api.modules.crm.domain.Receivable;
import com.company.ops.api.modules.crm.domain.ReceivableStatus;
import com.company.ops.api.modules.crm.domain.ServiceContract;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ApplyInvoiceRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ReceivableResponse;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.RegisterInvoiceRequest;
import com.company.ops.api.modules.crm.dto.CrmOperationsDtos.ReviewInvoiceRequest;
import com.company.ops.api.modules.crm.repository.ReceivableRepository;
import com.company.ops.api.modules.crm.repository.ServiceContractRepository;
import com.company.ops.api.modules.ledger.dto.LedgerDtos.PostingLine;
import com.company.ops.api.modules.ledger.service.LedgerService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 应收开票申请、审核与发票登记；从 CrmOperationsService 拆出。 */
@Service
public class CrmInvoiceService {
  private final ReceivableRepository receivableRepository;
  private final ServiceContractRepository contractRepository;
  private final LedgerService ledgerService;
  private final CrmOperationsService crmOperationsService;

  public CrmInvoiceService(
      ReceivableRepository receivableRepository,
      ServiceContractRepository contractRepository,
      LedgerService ledgerService,
      CrmOperationsService crmOperationsService) {
    this.receivableRepository = receivableRepository;
    this.contractRepository = contractRepository;
    this.ledgerService = ledgerService;
    this.crmOperationsService = crmOperationsService;
  }

  @Transactional
  public ReceivableResponse applyInvoice(UUID id, ApplyInvoiceRequest request) {
    Receivable receivable = receivableRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new BusinessException("应收单不存在"));
    crmOperationsService.assertCustomerAccess(receivable.getCustomerId());
    crmOperationsService.assertSettlesByOrder(receivable);
    if (receivable.getStatus() == ReceivableStatus.SETTLED) {
      throw new BusinessException("已核销应收不能申请开票");
    }
    if (receivable.getInvoiceNo() != null && !receivable.getInvoiceNo().isBlank()) {
      throw new BusinessException("该应收已登记发票");
    }
    if (receivable.getInvoiceRequestStatus() == InvoiceRequestStatus.PENDING_APPROVAL
        || receivable.getInvoiceRequestStatus() == InvoiceRequestStatus.APPROVED) {
      throw new BusinessException("该应收已提交开票申请，请勿重复提交");
    }
    receivable.setInvoiceRequested(true);
    receivable.setInvoiceRequestedBy(crmOperationsService.currentActorName());
    receivable.setInvoiceRequestedAt(OffsetDateTime.now());
    receivable.setInvoiceRequestRemark(request.remark());
    receivable.setInvoiceRequestStatus(InvoiceRequestStatus.PENDING_APPROVAL);
    receivable.setInvoiceReviewedBy(null);
    receivable.setInvoiceReviewedAt(null);
    receivable.setInvoiceReviewComment(null);
    return crmOperationsService.mapReceivable(receivableRepository.save(receivable));
  }

  @Transactional
  public ReceivableResponse reviewInvoice(UUID id, ReviewInvoiceRequest request) {
    Receivable receivable = receivableRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new BusinessException("应收单不存在"));
    crmOperationsService.assertCustomerAccess(receivable.getCustomerId());
    crmOperationsService.assertSettlesByOrder(receivable);
    if (receivable.getInvoiceRequestStatus() != InvoiceRequestStatus.PENDING_APPROVAL) {
      throw new BusinessException("只有待审核的开票申请可以处理");
    }
    String decision = request.decision().trim().toUpperCase();
    if (!decision.equals("APPROVED") && !decision.equals("REJECTED")) {
      throw new BusinessException("审核结论只能为通过或驳回");
    }
    if (decision.equals("REJECTED") && (request.comment() == null || request.comment().isBlank())) {
      throw new BusinessException("驳回时必须填写原因");
    }
    receivable.setInvoiceRequestStatus(InvoiceRequestStatus.valueOf(decision));
    receivable.setInvoiceReviewedBy(crmOperationsService.currentActorName());
    receivable.setInvoiceReviewedAt(OffsetDateTime.now());
    receivable.setInvoiceReviewComment(request.comment());
    return crmOperationsService.mapReceivable(receivableRepository.save(receivable));
  }

  @Transactional
  public ReceivableResponse registerInvoice(UUID id, RegisterInvoiceRequest request) {
    Receivable receivable = receivableRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new BusinessException("应收单不存在"));
    crmOperationsService.assertCustomerAccess(receivable.getCustomerId());
    crmOperationsService.assertSettlesByOrder(receivable);
    if (receivable.getStatus() == ReceivableStatus.SETTLED) {
      throw new BusinessException("已核销应收不能登记发票");
    }
    if (receivable.getInvoiceNo() != null && !receivable.getInvoiceNo().isBlank()) {
      throw new BusinessException("该应收已登记发票");
    }
    if (receivable.getInvoiceRequestStatus() != InvoiceRequestStatus.APPROVED) {
      throw new BusinessException("开票申请审核通过后才能登记发票");
    }
    receivable.setInvoiceNo(request.invoiceNo());
    receivable.setInvoiceDate(request.invoiceDate());
    receivable.setInvoiceRequestStatus(InvoiceRequestStatus.INVOICED);
    receivable.setStatus(receivable.getDueDate().isBefore(LocalDate.now())
        ? ReceivableStatus.OVERDUE
        : ReceivableStatus.PAYMENT_PENDING);
    Receivable saved = receivableRepository.save(receivable);
    if (!saved.isRevenueRecognized()) {
      BigDecimal taxRate = saved.getContractId() == null ? BigDecimal.valueOf(13)
          : contractRepository.findById(saved.getContractId()).map(ServiceContract::getTaxRate)
              .orElse(BigDecimal.valueOf(13));
      BigDecimal netAmount = netAmount(saved.getAmount(), taxRate);
      BigDecimal taxAmount = saved.getAmount().subtract(netAmount);
      ledgerService.post("INVOICE", saved.getCode(), request.invoiceDate(),
          "客户开票 " + saved.getCode(), List.of(
              new PostingLine("1122", "应收账款", saved.getAmount(), BigDecimal.ZERO, request.invoiceNo()),
              new PostingLine("6001", "主营业务收入", BigDecimal.ZERO, netAmount, saved.getCode()),
              new PostingLine("222101", "应交增值税-销项税额", BigDecimal.ZERO, taxAmount, request.invoiceNo())
          ));
    }
    return crmOperationsService.mapReceivable(saved);
  }

  private BigDecimal netAmount(BigDecimal amount, BigDecimal taxRate) {
    BigDecimal grossAmount = amount == null ? BigDecimal.ZERO : amount;
    BigDecimal rate = taxRate == null ? BigDecimal.valueOf(13) : taxRate;
    BigDecimal divisor = BigDecimal.ONE.add(rate.divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP));
    if (divisor.compareTo(BigDecimal.ZERO) <= 0) {
      return grossAmount.setScale(2, RoundingMode.HALF_UP);
    }
    return grossAmount.divide(divisor, 2, RoundingMode.HALF_UP);
  }
}
