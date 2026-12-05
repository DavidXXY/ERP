package com.company.ops.api.modules.inventory.service;

import static com.company.ops.api.common.util.MoneyUtils.amount;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.common.service.CodeGenerator;
import com.company.ops.api.modules.inventory.domain.InventoryPart;
import com.company.ops.api.modules.inventory.domain.InventoryStocktake;
import com.company.ops.api.modules.inventory.domain.InventoryStocktakeLine;
import com.company.ops.api.modules.inventory.domain.StockMovement;
import com.company.ops.api.modules.inventory.domain.StockMovementType;
import com.company.ops.api.modules.inventory.dto.StocktakeDtos.*;
import com.company.ops.api.modules.inventory.repository.InventoryPartRepository;
import com.company.ops.api.modules.inventory.repository.InventoryStocktakeLineRepository;
import com.company.ops.api.modules.inventory.repository.InventoryStocktakeRepository;
import com.company.ops.api.modules.inventory.repository.StockMovementRepository;
import com.company.ops.api.modules.ledger.dto.LedgerDtos.PostingLine;
import com.company.ops.api.modules.ledger.service.LedgerService;
import com.company.ops.api.modules.system.security.UserPrincipal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StocktakeService {
  /** 差异金额超过该阈值的盘点单必须复盘审批后才能过账。 */
  private static final BigDecimal REVIEW_THRESHOLD = new BigDecimal("5000");

  private final InventoryStocktakeRepository stocktakeRepository;
  private final InventoryStocktakeLineRepository lineRepository;
  private final InventoryPartRepository partRepository;
  private final StockMovementRepository movementRepository;
  private final CodeGenerator codeGenerator;
  private final LedgerService ledgerService;
  private final WarehouseService warehouseService;

  public StocktakeService(InventoryStocktakeRepository stocktakeRepository,
      InventoryStocktakeLineRepository lineRepository,
      InventoryPartRepository partRepository,
      StockMovementRepository movementRepository,
      CodeGenerator codeGenerator,
      LedgerService ledgerService,
      WarehouseService warehouseService) {
    this.stocktakeRepository = stocktakeRepository;
    this.lineRepository = lineRepository;
    this.partRepository = partRepository;
    this.movementRepository = movementRepository;
    this.codeGenerator = codeGenerator;
    this.ledgerService = ledgerService;
    this.warehouseService = warehouseService;
  }

  @Transactional(readOnly = true)
  public Page<StocktakeResponse> list(Pageable pageable) {
    Page<InventoryStocktake> stocktakes = stocktakeRepository.findAllByOrderByCreatedAtDesc(pageable);
    Map<UUID, List<InventoryStocktakeLine>> lines = lineRepository
        .findByStocktakeIdIn(stocktakes.getContent().stream().map(InventoryStocktake::getId).toList())
        .stream().collect(Collectors.groupingBy(InventoryStocktakeLine::getStocktakeId));
    return stocktakes.map(s -> toResponse(s, lines.getOrDefault(s.getId(), List.of())));
  }

  @Transactional(readOnly = true)
  public StocktakeResponse get(UUID id) {
    InventoryStocktake stocktake = requireStocktake(id);
    return toResponse(stocktake, lineRepository.findByStocktakeIdOrderByCreatedAtAsc(id));
  }

  @Transactional
  public StocktakeResponse create(CreateStocktakeRequest request) {
    String code = request.code() != null && !request.code().isBlank()
        ? request.code().trim() : codeGenerator.generate("STOCKTAKE");
    if (stocktakeRepository.existsByCode(code)) throw new BusinessException("盘点单号已存在");

    List<InventoryPart> parts = request.partIds() == null || request.partIds().isEmpty()
        ? partRepository.findAllByOrderByCreatedAtDesc()
        : partRepository.findAllById(request.partIds());
    if (parts.isEmpty()) throw new BusinessException("没有可盘点的物料");

    InventoryStocktake stocktake = new InventoryStocktake();
    stocktake.setCode(code);
    stocktake.setCountDate(request.countDate());
    stocktake.setStatus("DRAFT");
    stocktake.setRemark(request.remark());
    InventoryStocktake saved = stocktakeRepository.save(stocktake);

    List<InventoryStocktakeLine> lines = parts.stream().map(part -> {
      InventoryStocktakeLine line = new InventoryStocktakeLine();
      line.setStocktakeId(saved.getId());
      line.setPartId(part.getId());
      line.setPartName(part.getName());
      line.setBookQty(amount(part.getStockQty()));
      line.setUnitCost(amount(part.getUnitCost()));
      return line;
    }).toList();
    lineRepository.saveAll(lines);

    return toResponse(saved, lineRepository.findByStocktakeIdOrderByCreatedAtAsc(saved.getId()));
  }

  @Transactional
  public StocktakeResponse updateLine(UUID stocktakeId, UUID lineId, UpdateStocktakeLineRequest request) {
    InventoryStocktake stocktake = requireStocktake(stocktakeId);
    if (!"DRAFT".equals(stocktake.getStatus())) throw new BusinessException("只有草稿盘点单可以录入实盘数量");
    InventoryStocktakeLine line = lineRepository.findById(lineId)
        .orElseThrow(() -> new BusinessException("盘点明细不存在"));
    if (!line.getStocktakeId().equals(stocktakeId)) throw new BusinessException("盘点明细不属于该盘点单");
    line.setActualQty(amount(request.actualQty()));
    line.setDifference(line.getActualQty().subtract(line.getBookQty()));
    line.setRemark(request.remark());
    lineRepository.save(line);
    return toResponse(stocktake, lineRepository.findByStocktakeIdOrderByCreatedAtAsc(stocktakeId));
  }

  /** 提交复盘：锁定实盘数量并计算是否需要复盘审批。 */
  @Transactional
  public StocktakeResponse submit(UUID id) {
    InventoryStocktake stocktake = stocktakeRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new BusinessException("盘点单不存在"));
    if (!"DRAFT".equals(stocktake.getStatus())) throw new BusinessException("只有草稿盘点单可以提交复盘");
    List<InventoryStocktakeLine> lines = lineRepository.findByStocktakeIdOrderByCreatedAtAsc(id);
    if (lines.isEmpty()) throw new BusinessException("盘点单没有明细");
    boolean pending = lines.stream().anyMatch(line -> line.getActualQty() == null);
    if (pending) throw new BusinessException("仍有明细未录入实盘数量");
    BigDecimal differenceValue = differenceValue(lines);
    stocktake.setDifferenceValue(differenceValue);
    stocktake.setRequiresReview(differenceValue.compareTo(REVIEW_THRESHOLD) > 0);
    stocktake.setStatus("COUNTED");
    stocktake.setCountedBy(currentName());
    stocktake.setCountedAt(java.time.OffsetDateTime.now());
    stocktakeRepository.save(stocktake);
    return toResponse(stocktake, lines);
  }

  /** 复盘审批：差异超过阈值时必须由盘点人之外的人员确认。 */
  @Transactional
  public StocktakeResponse review(UUID id, ReviewStocktakeRequest request) {
    InventoryStocktake stocktake = stocktakeRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new BusinessException("盘点单不存在"));
    if (!"COUNTED".equals(stocktake.getStatus())) throw new BusinessException("只有已提交复盘的盘点单可以审批");
    String decision = request.decision().toUpperCase();
    if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
      throw new BusinessException("审批结论只能为 APPROVED 或 REJECTED");
    }
    String reviewer = currentName();
    if (reviewer.equals(stocktake.getCountedBy())) {
      throw new BusinessException("盘点人与复盘审批人必须分离");
    }
    if ("APPROVED".equals(decision)) {
      stocktake.setStatus("REVIEWED");
      stocktake.setReviewedBy(reviewer);
      stocktake.setReviewedAt(java.time.OffsetDateTime.now());
    } else {
      stocktake.setStatus("DRAFT");
      stocktake.setRequiresReview(true);
    }
    stocktake.setReviewComment(request.comment());
    stocktakeRepository.save(stocktake);
    return toResponse(stocktake, lineRepository.findByStocktakeIdOrderByCreatedAtAsc(id));
  }

  @Transactional
  public StocktakeResponse post(UUID id) {
    InventoryStocktake stocktake = stocktakeRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new BusinessException("盘点单不存在"));
    String status = stocktake.getStatus();
    if (!"DRAFT".equals(status) && !"COUNTED".equals(status) && !"REVIEWED".equals(status)) {
      throw new BusinessException("盘点单已过账或状态不允许");
    }
    List<InventoryStocktakeLine> lines = lineRepository.findByStocktakeIdOrderByCreatedAtAsc(id);
    if ("DRAFT".equals(status) && lines.stream().anyMatch(line -> line.getActualQty() == null)) {
      throw new BusinessException("仍有明细未录入实盘数量，不能过账");
    }
    BigDecimal differenceValue = differenceValue(lines);
    if ("DRAFT".equals(status) && differenceValue.compareTo(REVIEW_THRESHOLD) > 0) {
      throw new BusinessException("盘点差异金额 " + differenceValue + " 超过阈值，请提交复盘审批");
    }
    if ("COUNTED".equals(status) && stocktake.isRequiresReview()) {
      throw new BusinessException("盘点差异需复盘审批后才能过账");
    }
    stocktake.setDifferenceValue(differenceValue);
    BigDecimal gainAmount = BigDecimal.ZERO;
    BigDecimal lossAmount = BigDecimal.ZERO;
    for (InventoryStocktakeLine line : lines) {
      if (line.getDifference() == null || line.getDifference().signum() == 0) continue;
      InventoryPart part = partRepository.findByIdForUpdate(line.getPartId())
          .orElseThrow(() -> new BusinessException("物料不存在：" + line.getPartName()));
      part.setStockQty(part.getStockQty().add(line.getDifference()));
      warehouseService.adjust(null, part.getId(), line.getDifference());
      partRepository.save(part);
      saveMovement(part.getId(), StockMovementType.ADJUSTMENT, line.getDifference().abs(),
          line.getUnitCost(), line.getDifference(), stocktake.getCode(), "盘点差异调整 " + stocktake.getCode());
      BigDecimal lineValue = amount(line.getUnitCost()).multiply(line.getDifference().abs());
      if (line.getDifference().signum() > 0) gainAmount = gainAmount.add(lineValue);
      else lossAmount = lossAmount.add(lineValue);
    }
    postStocktakeLedger(stocktake, gainAmount, lossAmount);
    stocktake.setStatus("POSTED");
    stocktakeRepository.save(stocktake);
    return toResponse(stocktake, lines);
  }

  private BigDecimal differenceValue(List<InventoryStocktakeLine> lines) {
    return lines.stream()
        .filter(line -> line.getDifference() != null)
        .map(line -> amount(line.getUnitCost()).multiply(line.getDifference().abs()))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  private void postStocktakeLedger(InventoryStocktake stocktake, BigDecimal gainAmount, BigDecimal lossAmount) {
    LocalDate voucherDate = stocktake.getCountDate() != null ? stocktake.getCountDate() : LocalDate.now();
    if (gainAmount.signum() > 0) {
      ledgerService.post("STOCKTAKE_GAIN", stocktake.getCode(), voucherDate,
          "盘点盘盈 " + stocktake.getCode(), List.of(
              new PostingLine("1405", "库存商品", gainAmount, BigDecimal.ZERO, "盘盈入库"),
              new PostingLine("6602", "管理费用", BigDecimal.ZERO, gainAmount, "盘盈冲减管理费用")));
    }
    if (lossAmount.signum() > 0) {
      ledgerService.post("STOCKTAKE_LOSS", stocktake.getCode(), voucherDate,
          "盘点盘亏 " + stocktake.getCode(), List.of(
              new PostingLine("6602", "管理费用", lossAmount, BigDecimal.ZERO, "盘亏计入管理费用"),
              new PostingLine("1405", "库存商品", BigDecimal.ZERO, lossAmount, "盘亏出库")));
    }
  }

  private void saveMovement(UUID partId, StockMovementType type, BigDecimal quantity,
      BigDecimal unitCost, BigDecimal signedAmount, String sourceNo, String remark) {
    StockMovement movement = new StockMovement();
    movement.setPartId(partId);
    movement.setMovementType(type);
    movement.setQuantity(quantity);
    movement.setUnitCost(amount(unitCost));
    movement.setAmount(signedAmount);
    movement.setSourceNo(sourceNo);
    movement.setRemark(remark);
    movement.setOperatorName(currentName());
    movementRepository.save(movement);
  }

  private InventoryStocktake requireStocktake(UUID id) {
    return stocktakeRepository.findById(id).orElseThrow(() -> new BusinessException("盘点单不存在"));
  }

  private StocktakeResponse toResponse(InventoryStocktake s, List<InventoryStocktakeLine> lines) {
    return new StocktakeResponse(s.getId(), s.getCode(), s.getCountDate(), s.getStatus(), s.getRemark(),
        lines.stream().map(l -> new StocktakeLineResponse(l.getId(), l.getPartId(), l.getPartName(),
            l.getBookQty(), l.getActualQty(), l.getDifference(), l.getUnitCost(), l.getRemark())).toList(),
        s.getCountedBy(), s.getCountedAt(), s.getReviewedBy(), s.getReviewedAt(), s.getReviewComment(),
        s.getDifferenceValue(), s.isRequiresReview());
  }

  private String currentName() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal
        ? principal.displayName() : "系统";
  }
}