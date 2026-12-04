package com.company.ops.api.modules.finance.service;

import static com.company.ops.api.common.util.MoneyUtils.amount;
import static com.company.ops.api.modules.ledger.dto.LedgerDtos.PostingLine;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.common.service.CodeGenerator;
import com.company.ops.api.modules.crm.domain.Receivable;
import com.company.ops.api.modules.crm.domain.ReceivableStatus;
import com.company.ops.api.modules.crm.domain.ServiceContract;
import com.company.ops.api.modules.crm.repository.ReceivableRepository;
import com.company.ops.api.modules.crm.repository.ServiceContractRepository;
import com.company.ops.api.modules.finance.domain.ContractMilestone;
import com.company.ops.api.modules.finance.domain.RevenueRecognition;
import com.company.ops.api.modules.finance.dto.RevenueRecognitionDtos.*;
import com.company.ops.api.modules.finance.repository.ContractMilestoneRepository;
import com.company.ops.api.modules.finance.repository.RevenueRecognitionRepository;
import com.company.ops.api.modules.ledger.service.LedgerService;
import com.company.ops.api.modules.system.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RevenueRecognitionService {

  private final ContractMilestoneRepository milestoneRepository;
  private final RevenueRecognitionRepository recognitionRepository;
  private final ServiceContractRepository contractRepository;
  private final RevenueLedgerService revenueLedgerService;
  private final LedgerService ledgerService;
  private final ReceivableRepository receivableRepository;
  private final CodeGenerator codeGenerator;

  public RevenueRecognitionService(ContractMilestoneRepository milestoneRepository,
      RevenueRecognitionRepository recognitionRepository,
      ServiceContractRepository contractRepository,
      RevenueLedgerService revenueLedgerService,
      LedgerService ledgerService,
      ReceivableRepository receivableRepository,
      CodeGenerator codeGenerator) {
    this.milestoneRepository = milestoneRepository;
    this.recognitionRepository = recognitionRepository;
    this.contractRepository = contractRepository;
    this.revenueLedgerService = revenueLedgerService;
    this.ledgerService = ledgerService;
    this.receivableRepository = receivableRepository;
    this.codeGenerator = codeGenerator;
  }

  @Transactional(readOnly = true)
  public List<MilestoneResponse> listMilestones(UUID contractId) {
    return milestoneRepository.findByContractIdOrderByCreatedAtAsc(contractId).stream()
        .map(this::toMilestoneResponse).toList();
  }

  @Transactional
  public MilestoneResponse createMilestone(CreateMilestoneRequest request) {
    if (!contractRepository.existsById(request.contractId())) {
      throw new BusinessException("合同不存在");
    }
    ContractMilestone milestone = new ContractMilestone();
    milestone.setContractId(request.contractId());
    milestone.setName(request.name());
    milestone.setAmount(request.amount());
    milestone.setPlannedDate(request.plannedDate());
    milestone.setRemark(request.remark());
    return toMilestoneResponse(milestoneRepository.save(milestone));
  }

  @Transactional
  public MilestoneResponse recognizeMilestone(UUID milestoneId, RecognizeMilestoneRequest request) {
    ContractMilestone milestone = milestoneRepository.findByIdForUpdate(milestoneId)
        .orElseThrow(() -> new BusinessException("履约里程碑不存在"));
    if (!"PENDING".equals(milestone.getStatus())) throw new BusinessException("该里程碑已确认收入");

    ServiceContract contract = revenueLedgerService.lockContract(milestone.getContractId());
    BigDecimal netRevenue = amount(milestone.getAmount());
    if (netRevenue.signum() <= 0) throw new BusinessException("里程碑金额必须大于 0");
    revenueLedgerService.ensureCapacity(contract, netRevenue);

    BigDecimal taxRate = contract.getTaxRate() == null ? BigDecimal.valueOf(13) : contract.getTaxRate();
    BigDecimal grossRevenue = netRevenue.multiply(BigDecimal.ONE.add(
        taxRate.divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP)))
        .setScale(2, RoundingMode.HALF_UP);
    BigDecimal taxAmount = grossRevenue.subtract(netRevenue);

    String code = codeGenerator.generate("REVENUE_RECOGNITION");
    ledgerService.post("REVENUE_RECOGNITION", code, request.recognizeDate(),
        "收入确认 " + milestone.getName(),
        List.of(
            new PostingLine("1122", "应收账款", grossRevenue, BigDecimal.ZERO, "收入确认 " + milestone.getName()),
            new PostingLine("6001", "主营业务收入", BigDecimal.ZERO, netRevenue, "收入确认 " + milestone.getName()),
            new PostingLine("222101", "应交增值税-销项税额", BigDecimal.ZERO, taxAmount, "收入确认 " + milestone.getName())));

    revenueLedgerService.record(contract.getId(), milestone.getId(),
        RevenueRecognition.SOURCE_CONTRACT_MILESTONE, milestone.getId(), code,
        netRevenue, taxAmount, grossRevenue, taxRate, request.recognizeDate(),
        currentName(), milestone.getName());

    String receivableSourceNo = "MILE-" + milestone.getId();
    if (!receivableRepository.existsBySourceNo(receivableSourceNo)) {
      Receivable receivable = new Receivable();
      receivable.setCustomerId(contract.getCustomerId());
      receivable.setContractId(contract.getId());
      receivable.setCode(codeGenerator.generate("RECEIVABLE"));
      receivable.setSourceNo(receivableSourceNo);
      receivable.setAmount(grossRevenue);
      receivable.setSettledAmount(BigDecimal.ZERO);
      receivable.setDueDate(request.recognizeDate().plusDays(30));
      receivable.setStatus(ReceivableStatus.INVOICE_PENDING);
      receivable.setRevenueRecognized(true);
      receivableRepository.save(receivable);
    }

    milestone.setStatus("RECOGNIZED");
    milestone.setRecognizedDate(request.recognizeDate());
    milestone.setRecognizedBy(currentName());
    return toMilestoneResponse(milestoneRepository.save(milestone));
  }

  @Transactional(readOnly = true)
  public Page<RecognitionResponse> listRecognitions(Pageable pageable) {
    return recognitionRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toRecognitionResponse);
  }

  @Transactional(readOnly = true)
  public ContractRevenueReconciliation reconciliation(UUID contractId) {
    ServiceContract contract = contractRepository.findById(contractId)
        .orElseThrow(() -> new BusinessException("合同不存在"));
    List<RevenueRecognition> rows = recognitionRepository.findByContractIdOrderByRecognizeDateAsc(contractId);

    BigDecimal recognizedNet = rows.stream().map(RevenueRecognition::getAmount)
        .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal recognizedTax = rows.stream().map(RevenueRecognition::getTaxAmount)
        .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal recognizedGross = rows.stream().map(r -> r.getGrossAmount() == null ? r.getAmount() : r.getGrossAmount())
        .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

    BigDecimal netCap = revenueLedgerService.contractNetCap(contract);
    BigDecimal remaining = netCap == null ? null : netCap.subtract(recognizedNet);
    Map<String, BigDecimal> bySource = rows.stream().collect(Collectors.groupingBy(
        r -> r.getSourceType() == null ? RevenueRecognition.SOURCE_CONTRACT_MILESTONE : r.getSourceType(),
        Collectors.reducing(BigDecimal.ZERO, RevenueRecognition::getAmount, BigDecimal::add)));
    Map<String, Long> sourceCounts = rows.stream().filter(r -> r.getSourceId() != null)
        .collect(Collectors.groupingBy(r -> r.getSourceType() + "|" + r.getSourceId(), Collectors.counting()));

    List<ReconciliationItem> items = rows.stream().map(r -> new ReconciliationItem(
        r.getSourceType(), r.getSourceNo(), r.getRecognizeDate(), amount(r.getAmount()),
        amount(r.getTaxAmount()), amount(r.getGrossAmount() == null ? r.getAmount() : r.getGrossAmount()),
        r.getRecognizedBy(), r.getRemark())).toList();

    return new ContractRevenueReconciliation(
        contract.getId(), contract.getCode(), contract.getProjectName(), contract.getCustomerId(),
        contract.getAmount(), netCap, contract.getTaxRate(),
        recognizedNet, recognizedTax, recognizedGross, remaining,
        bySource.getOrDefault(RevenueRecognition.SOURCE_SALES_SHIPMENT, BigDecimal.ZERO),
        bySource.getOrDefault(RevenueRecognition.SOURCE_CONTRACT_MILESTONE, BigDecimal.ZERO),
        bySource.getOrDefault(RevenueRecognition.SOURCE_SALES_RETURN, BigDecimal.ZERO),
        remaining != null && remaining.compareTo(new BigDecimal("-0.01")) < 0,
        sourceCounts.values().stream().anyMatch(count -> count > 1),
        items);
  }

  private RecognitionResponse toRecognitionResponse(RevenueRecognition r) {
    return new RecognitionResponse(r.getId(), r.getCode(), r.getContractId(), r.getMilestoneId(),
        r.getSourceType(), r.getSourceNo(), amount(r.getAmount()), amount(r.getTaxAmount()),
        amount(r.getGrossAmount() == null ? r.getAmount() : r.getGrossAmount()),
        r.getRecognizeDate(), r.getRecognizedBy(), r.getRemark());
  }

  private MilestoneResponse toMilestoneResponse(ContractMilestone m) {
    return new MilestoneResponse(m.getId(), m.getContractId(), m.getName(), amount(m.getAmount()),
        m.getPlannedDate(), m.getStatus(), m.getRecognizedDate(), m.getRecognizedBy(), m.getRemark());
  }

  private String currentName() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal
        ? principal.displayName() : "系统";
  }
}
