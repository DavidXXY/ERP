package com.company.ops.api.modules.finance.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.crm.domain.ServiceContract;
import com.company.ops.api.modules.crm.repository.ServiceContractRepository;
import com.company.ops.api.modules.finance.domain.RevenueRecognition;
import com.company.ops.api.modules.finance.repository.RevenueRecognitionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 收入确认台账：销售发货、销售退货、合同里程碑共用一张台账， 按合同累计未税收入防止重复确认或超出合同可确认上限。
 */
@Service
public class RevenueLedgerService {

  private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

  private final RevenueRecognitionRepository recognitionRepository;
  private final ServiceContractRepository contractRepository;

  public RevenueLedgerService(RevenueRecognitionRepository recognitionRepository,
      ServiceContractRepository contractRepository) {
    this.recognitionRepository = recognitionRepository;
    this.contractRepository = contractRepository;
  }

  @Transactional
  public ServiceContract lockContract(UUID contractId) {
    return contractRepository.findByIdForUpdate(contractId)
        .orElseThrow(() -> new BusinessException("合同不存在"));
  }

  public BigDecimal contractNetCap(ServiceContract contract) {
    if (contract == null || contract.getAmount() == null) return null;
    BigDecimal rate = contract.getTaxRate() == null ? BigDecimal.valueOf(13) : contract.getTaxRate();
    BigDecimal divisor = BigDecimal.ONE.add(rate.divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP));
    return contract.getAmount().divide(divisor, 2, RoundingMode.HALF_UP);
  }

  public void ensureCapacity(ServiceContract contract, BigDecimal additionalNet) {
    if (contract == null || additionalNet == null || additionalNet.signum() <= 0) return;
    BigDecimal cap = contractNetCap(contract);
    if (cap == null) return;
    BigDecimal used = recognitionRepository.sumNetByContractId(contract.getId());
    BigDecimal after = used.add(additionalNet);
    if (after.compareTo(cap.add(TOLERANCE)) > 0) {
      throw new BusinessException("合同可确认收入不足：未税上限 " + cap + "，已确认 " + used
          + "，本次 " + additionalNet + "，剩余 " + cap.subtract(used));
    }
  }

  @Transactional
  public RevenueRecognition record(UUID contractId, UUID milestoneId, String sourceType, UUID sourceId,
      String sourceNo, BigDecimal netAmount, BigDecimal taxAmount, BigDecimal grossAmount,
      BigDecimal taxRate, LocalDate recognizeDate, String operator, String remark) {
    if (sourceId != null) {
      var existing = recognitionRepository.findBySourceTypeAndSourceId(sourceType, sourceId);
      if (existing.isPresent()) return existing.get();
    }
    RevenueRecognition recognition = new RevenueRecognition();
    recognition.setContractId(contractId);
    recognition.setMilestoneId(milestoneId);
    recognition.setSourceType(sourceType);
    recognition.setSourceId(sourceId);
    recognition.setSourceNo(sourceNo);
    recognition.setCode(sourceNo);
    recognition.setAmount(netAmount);
    recognition.setTaxAmount(taxAmount == null ? BigDecimal.ZERO : taxAmount);
    recognition.setGrossAmount(grossAmount == null ? netAmount : grossAmount);
    recognition.setTaxRate(taxRate);
    recognition.setRecognizeDate(recognizeDate);
    recognition.setRecognizedBy(operator);
    recognition.setRemark(remark);
    return recognitionRepository.save(recognition);
  }
}
