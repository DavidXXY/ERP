package com.company.ops.api.modules.inventory.service;

import com.company.ops.api.common.delete.DeleteGovernanceService;
import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.common.service.CodeGenerator;
import com.company.ops.api.modules.inventory.domain.InventoryIssueLine;
import com.company.ops.api.modules.inventory.domain.InventoryIssueOrder;
import com.company.ops.api.modules.inventory.domain.InventoryIssueStatus;
import com.company.ops.api.modules.inventory.domain.InventoryPart;
import com.company.ops.api.modules.inventory.domain.InventoryReturnLine;
import com.company.ops.api.modules.inventory.domain.InventoryReturnOrder;
import com.company.ops.api.modules.inventory.domain.StockMovement;
import com.company.ops.api.modules.inventory.domain.StockMovementType;
import com.company.ops.api.modules.inventory.dto.CreateMaterialIssueRequest;
import com.company.ops.api.modules.inventory.dto.CreateMaterialReturnRequest;
import com.company.ops.api.modules.inventory.dto.CreateStockMovementRequest;
import com.company.ops.api.modules.inventory.dto.InventoryPartResponse;
import com.company.ops.api.modules.inventory.dto.InventoryProjectOptionResponse;
import com.company.ops.api.modules.inventory.dto.MaterialIssueLineRequest;
import com.company.ops.api.modules.inventory.dto.MaterialIssueLineResponse;
import com.company.ops.api.modules.inventory.dto.MaterialIssueResponse;
import com.company.ops.api.modules.inventory.dto.MaterialReturnLineResponse;
import com.company.ops.api.modules.inventory.dto.MaterialReturnResponse;
import com.company.ops.api.modules.inventory.dto.ReplenishmentSuggestionResponse;
import com.company.ops.api.modules.inventory.dto.StockMovementResponse;
import com.company.ops.api.modules.inventory.repository.InventoryIssueLineRepository;
import com.company.ops.api.modules.inventory.repository.InventoryIssueOrderRepository;
import com.company.ops.api.modules.inventory.repository.InventoryPartRepository;
import com.company.ops.api.modules.inventory.repository.InventoryReturnLineRepository;
import com.company.ops.api.modules.inventory.repository.InventoryReturnOrderRepository;
import com.company.ops.api.modules.inventory.repository.StockMovementRepository;
import com.company.ops.api.modules.inventory.service.WarehouseService;
import com.company.ops.api.modules.project.domain.Project;
import com.company.ops.api.modules.system.security.UserPrincipal;
import com.company.ops.api.modules.project.domain.ProjectApprovalStatus;
import com.company.ops.api.modules.project.domain.ProjectCostCategory;
import com.company.ops.api.modules.project.domain.ProjectCostSource;
import com.company.ops.api.modules.project.domain.ProjectStage;
import com.company.ops.api.modules.project.repository.ProjectRepository;
import com.company.ops.api.modules.project.service.ProjectCostLedgerService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import static com.company.ops.api.common.util.MoneyUtils.amount;

@Service
public class InventoryService {

  private CodeGenerator codeGenerator;
  private final InventoryPartRepository partRepository;
  private final StockMovementRepository movementRepository;
  private final InventoryIssueOrderRepository issueRepository;
  private final InventoryIssueLineRepository issueLineRepository;
  private final InventoryReturnOrderRepository returnRepository;
  private final InventoryReturnLineRepository returnLineRepository;
  private final ProjectRepository projectRepository;
  private final ProjectCostLedgerService costLedger;
  private final DeleteGovernanceService deleteGovernanceService;
  private final WarehouseService warehouseService;

  public InventoryService(InventoryPartRepository partRepository,
      StockMovementRepository movementRepository,
      InventoryIssueOrderRepository issueRepository,
      InventoryIssueLineRepository issueLineRepository,
      InventoryReturnOrderRepository returnRepository,
      InventoryReturnLineRepository returnLineRepository,
      ProjectRepository projectRepository,
      ProjectCostLedgerService costLedger,
      CodeGenerator codeGenerator,
      DeleteGovernanceService deleteGovernanceService,
      WarehouseService warehouseService) {
    this.codeGenerator = codeGenerator;
    this.partRepository = partRepository;
    this.movementRepository = movementRepository;
    this.issueRepository = issueRepository;
    this.issueLineRepository = issueLineRepository;
    this.returnRepository = returnRepository;
    this.returnLineRepository = returnLineRepository;
    this.projectRepository = projectRepository;
    this.costLedger = costLedger;
    this.deleteGovernanceService = deleteGovernanceService;
    this.warehouseService = warehouseService;
  }

  @Transactional(readOnly = true)
  public List<InventoryPartResponse> listParts() {
    return visibleParts().stream()
        .map(this::toPartResponse)
        .toList();
  }

  @Transactional(readOnly = true)
  public Page<InventoryPartResponse> listParts(Pageable pageable) {
    Set<UUID> hiddenIds = deleteGovernanceService.hiddenIds("MATERIAL");
    Page<InventoryPart> parts = hiddenIds.isEmpty()
        ? partRepository.findAllByOrderByCreatedAtDesc(pageable)
        : partRepository.findAllVisible(hiddenIds, pageable);
    return parts.map(this::toPartResponse);
  }

  @Transactional(readOnly = true)
  public List<ReplenishmentSuggestionResponse> replenishmentSuggestions() {
    OffsetDateTime since = OffsetDateTime.now().minusDays(30);
    Map<UUID, BigDecimal> outboundByPart = movementRepository.sumQuantityByPartSince(
        since, List.of(StockMovementType.OUTBOUND, StockMovementType.SCRAP)).stream()
        .collect(Collectors.toMap(row -> (UUID) row[0], row -> amount((BigDecimal) row[1])));
    return visibleParts().stream()
        .map(part -> toReplenishmentSuggestion(part, outboundByPart.getOrDefault(part.getId(), BigDecimal.ZERO)))
        .filter(item -> item.suggestedQty().compareTo(BigDecimal.ZERO) > 0)
        .sorted((a, b) -> priorityRank(a.priority()) - priorityRank(b.priority()))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<InventoryProjectOptionResponse> listEligibleProjects() {
    return projectRepository.findAllByOrderByCreatedAtDesc().stream()
        .filter(project -> project.getApprovalStatus() == ProjectApprovalStatus.APPROVED)
        .filter(project -> project.getStage() != ProjectStage.CLOSED)
        .map(project -> new InventoryProjectOptionResponse(
            project.getId(),
            project.getCode(),
            project.getName(),
            project.getManagerName(),
            project.getStage()
        ))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<StockMovementResponse> listMovements(UUID partId) {
    InventoryPart part = partRepository.findById(partId)
        .orElseThrow(() -> new BusinessException("物料不存在"));
    String partName = part.getName();
    return movementRepository.findByPartIdOrderByCreatedAtDesc(partId).stream()
        .map(m -> toMovementResponse(m, partName))
        .toList();
  }

  @Transactional(readOnly = true)
  public Page<StockMovementResponse> listMovements(UUID partId, Pageable pageable) {
    InventoryPart part = partRepository.findById(partId)
        .orElseThrow(() -> new BusinessException("物料不存在"));
    String partName = part.getName();
    return movementRepository.findByPartIdOrderByCreatedAtDesc(partId, pageable)
        .map(m -> toMovementResponse(m, partName));
  }

  @Transactional(readOnly = true)
  public Page<StockMovementResponse> listMovements(Pageable pageable) {
    Page<StockMovement> page = movementRepository.findAllByOrderByCreatedAtDesc(pageable);
    Set<UUID> partIds = page.getContent().stream()
        .map(StockMovement::getPartId)
        .collect(Collectors.toSet());
    Map<UUID, String> names = partRepository.findAllById(partIds).stream()
        .collect(Collectors.toMap(InventoryPart::getId, InventoryPart::getName));
    return page.map(m -> toMovementResponse(m, names.get(m.getPartId())));
  }

  @Transactional
  public InventoryPartResponse createMovement(UUID partId, CreateStockMovementRequest request) {
    if (request.movementType() == StockMovementType.OUTBOUND
        || request.movementType() == StockMovementType.RETURN) {
      throw new BusinessException("项目领料和退料必须通过领退料单办理");
    }
    InventoryPart part = partRepository.findByIdForUpdate(partId)
        .orElseThrow(() -> new BusinessException("物料不存在"));
    BigDecimal nextQty = part.getStockQty().add(toDelta(request.movementType(), request.quantity()));
    if (nextQty.compareTo(BigDecimal.ZERO) < 0) {
      throw new BusinessException("库存不足，无法完成出库");
    }
    BigDecimal unitCost = part.getUnitCost();
    if (request.movementType() == StockMovementType.INBOUND) {
      BigDecimal inboundCost = request.unitCost() != null && request.unitCost().signum() > 0
          ? request.unitCost() : part.getUnitCost();
      unitCost = nextQty.signum() == 0 ? inboundCost
          : part.getStockQty().multiply(part.getUnitCost())
              .add(request.quantity().multiply(inboundCost))
              .divide(nextQty, 4, java.math.RoundingMode.HALF_UP);
      part.setUnitCost(unitCost);
    }
    saveMovement(partId, request.movementType(), request.quantity(), unitCost,
        request.sourceNo(), request.remark());
    warehouseService.adjust(null, partId, toDelta(request.movementType(), request.quantity()));
    part.setStockQty(nextQty);
    return toPartResponse(partRepository.save(part));
  }

  @Transactional(readOnly = true)
  public List<MaterialIssueResponse> listIssues() {
    List<InventoryIssueOrder> orders = issueRepository.findAllByOrderByIssueDateDescCreatedAtDesc();
    Map<UUID, Project> projects = projectMap(orders.stream().map(InventoryIssueOrder::getProjectId).distinct().toList());
    Map<UUID, List<InventoryIssueLine>> lines = issueLinesByOrder(orders.stream().map(InventoryIssueOrder::getId).toList());
    return orders.stream()
        .map(order -> toIssueResponse(order, projects.get(order.getProjectId()), lines.getOrDefault(order.getId(), List.of())))
        .toList();
  }

  @Transactional(readOnly = true)
  public Page<MaterialIssueResponse> listIssues(Pageable pageable) {
    Page<InventoryIssueOrder> orders = issueRepository.findAllByOrderByIssueDateDescCreatedAtDesc(pageable);
    Map<UUID, Project> projects = projectMap(orders.stream().map(InventoryIssueOrder::getProjectId).distinct().toList());
    Map<UUID, List<InventoryIssueLine>> lines = issueLinesByOrder(orders.stream().map(InventoryIssueOrder::getId).toList());
    return orders.map(order -> toIssueResponse(order, projects.get(order.getProjectId()),
        lines.getOrDefault(order.getId(), List.of())));
  }

  @Transactional
  public MaterialIssueResponse createIssue(CreateMaterialIssueRequest request) {
    String issueCode = request.code() != null && !request.code().isBlank()
        ? request.code().trim()
        : codeGenerator.generate("ISSUE");
    if (issueRepository.existsByCode(issueCode)) {
      throw new BusinessException("领料单号已存在");
    }
    validateUniqueParts(request.lines());
    Project project = requireExecutableProject(request.projectId());
    Map<UUID, InventoryPart> parts = lockParts(request.lines().stream().map(MaterialIssueLineRequest::partId).toList());

    InventoryIssueOrder order = new InventoryIssueOrder();
    order.setCode(issueCode);
    order.setProjectId(project.getId());
    order.setIssueDate(request.issueDate());
    order.setReceiverName(request.receiverName());
    order.setPurpose(request.purpose());
    order.setStatus(InventoryIssueStatus.POSTED);
    order.setWarehouseId(warehouseService.defaultWarehouse().getId());
    InventoryIssueOrder savedOrder = issueRepository.save(order);

    BigDecimal total = BigDecimal.ZERO;
    List<InventoryIssueLine> lines = request.lines().stream().map(item -> {
      InventoryPart part = parts.get(item.partId());
      if (part.getStockQty().compareTo(item.quantity()) < 0) {
        throw new BusinessException(part.getName() + "库存不足，当前库存" + part.getStockQty());
      }
      BigDecimal lineAmount = item.quantity().multiply(amount(part.getUnitCost()));
      InventoryIssueLine line = new InventoryIssueLine();
      line.setIssueId(savedOrder.getId());
      line.setPartId(part.getId());
      line.setPartName(part.getName());
      line.setQuantity(item.quantity());
      line.setReturnedQty(BigDecimal.ZERO);
      line.setUnitCost(amount(part.getUnitCost()));
      line.setAmount(lineAmount);
      part.setStockQty(part.getStockQty().subtract(item.quantity()));
      warehouseService.adjust(null, part.getId(), item.quantity().negate());
      saveMovement(part.getId(), StockMovementType.OUTBOUND, item.quantity(), line.getUnitCost(),
          issueCode, "项目领料 " + project.getCode() + " · " + request.purpose());
      return line;
    }).toList();
    issueLineRepository.saveAll(lines);
    partRepository.saveAll(parts.values());
    total = lines.stream().map(InventoryIssueLine::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    savedOrder.setTotalAmount(total);
    issueRepository.save(savedOrder);
    createProjectCost(project, issueCode, request.issueDate(), total, false,
        "项目领料：" + request.purpose());
    return toIssueResponse(savedOrder, project, lines);
  }

  @Transactional(readOnly = true)
  public List<MaterialReturnResponse> listReturns() {
    List<InventoryReturnOrder> orders = returnRepository.findAllByOrderByReturnDateDescCreatedAtDesc();
    Map<UUID, InventoryIssueOrder> issues = issueRepository.findAllById(
        orders.stream().map(InventoryReturnOrder::getIssueId).distinct().toList()
    ).stream().collect(Collectors.toMap(InventoryIssueOrder::getId, Function.identity()));
    Map<UUID, Project> projects = projectMap(orders.stream().map(InventoryReturnOrder::getProjectId).distinct().toList());
    Map<UUID, List<InventoryReturnLine>> lines = returnLinesByOrder(orders.stream().map(InventoryReturnOrder::getId).toList());
    return orders.stream()
        .map(order -> toReturnResponse(
            order,
            issues.get(order.getIssueId()),
            projects.get(order.getProjectId()),
            lines.getOrDefault(order.getId(), List.of())
        ))
        .toList();
  }

  @Transactional(readOnly = true)
  public Page<MaterialReturnResponse> listReturns(Pageable pageable) {
    Page<InventoryReturnOrder> orders = returnRepository.findAllByOrderByReturnDateDescCreatedAtDesc(pageable);
    Map<UUID, InventoryIssueOrder> issues = issueRepository.findAllById(
        orders.stream().map(InventoryReturnOrder::getIssueId).distinct().toList())
        .stream().collect(Collectors.toMap(InventoryIssueOrder::getId, Function.identity()));
    Map<UUID, Project> projects = projectMap(orders.stream().map(InventoryReturnOrder::getProjectId).distinct().toList());
    Map<UUID, List<InventoryReturnLine>> lines = returnLinesByOrder(orders.stream().map(InventoryReturnOrder::getId).toList());
    return orders.map(order -> toReturnResponse(order, issues.get(order.getIssueId()),
        projects.get(order.getProjectId()), lines.getOrDefault(order.getId(), List.of())));
  }

  @Transactional
  public MaterialReturnResponse createReturn(UUID issueId, CreateMaterialReturnRequest request) {
    String returnCode = request.code() != null && !request.code().isBlank()
        ? request.code().trim()
        : codeGenerator.generate("RETURN_ORDER");
    if (returnRepository.existsByCode(returnCode)) {
      throw new BusinessException("退料单号已存在");
    }
    InventoryIssueOrder issue = issueRepository.findById(issueId)
        .orElseThrow(() -> new BusinessException("领料单不存在"));
    if (issue.getStatus() == InventoryIssueStatus.FULLY_RETURNED) {
      throw new BusinessException("该领料单已全部退回");
    }
    Project project = requireExecutableProject(issue.getProjectId());
    Set<UUID> requestedLineIds = new HashSet<>();
    request.lines().forEach(item -> {
      if (!requestedLineIds.add(item.issueLineId())) {
        throw new BusinessException("同一领料明细不能重复退料");
      }
    });
    Map<UUID, InventoryIssueLine> issueLines = issueLineRepository.findAllById(requestedLineIds).stream()
        .collect(Collectors.toMap(InventoryIssueLine::getId, Function.identity()));
    if (issueLines.size() != requestedLineIds.size()
        || issueLines.values().stream().anyMatch(line -> !line.getIssueId().equals(issueId))) {
      throw new BusinessException("退料明细不属于该领料单");
    }
    Map<UUID, InventoryPart> parts = lockParts(issueLines.values().stream().map(InventoryIssueLine::getPartId).toList());

    InventoryReturnOrder returnOrder = new InventoryReturnOrder();
    returnOrder.setCode(returnCode);
    returnOrder.setIssueId(issue.getId());
    returnOrder.setProjectId(project.getId());
    returnOrder.setReturnDate(request.returnDate());
    returnOrder.setHandlerName(request.handlerName());
    returnOrder.setReason(request.reason().trim());
    InventoryReturnOrder savedReturn = returnRepository.save(returnOrder);

    List<InventoryReturnLine> returnLines = request.lines().stream().map(item -> {
      InventoryIssueLine issueLine = issueLines.get(item.issueLineId());
      BigDecimal returnable = issueLine.getQuantity().subtract(issueLine.getReturnedQty());
      if (item.quantity().compareTo(returnable) > 0) {
        throw new BusinessException(issueLine.getPartName() + "退料数量超过可退数量" + returnable);
      }
      InventoryPart part = parts.get(issueLine.getPartId());
      BigDecimal lineAmount = item.quantity().multiply(issueLine.getUnitCost());
      InventoryReturnLine line = new InventoryReturnLine();
      line.setReturnId(savedReturn.getId());
      line.setIssueLineId(issueLine.getId());
      line.setPartId(issueLine.getPartId());
      line.setPartName(issueLine.getPartName());
      line.setQuantity(item.quantity());
      line.setUnitCost(issueLine.getUnitCost());
      line.setAmount(lineAmount);
      issueLine.setReturnedQty(issueLine.getReturnedQty().add(item.quantity()));
      part.setStockQty(part.getStockQty().add(item.quantity()));
      warehouseService.adjust(null, part.getId(), item.quantity());
      saveMovement(part.getId(), StockMovementType.RETURN, item.quantity(), line.getUnitCost(),
          returnCode, "项目退料 " + project.getCode() + " · 原领料单 " + issue.getCode()
              + " · " + request.reason().trim());
      return line;
    }).toList();
    returnLineRepository.saveAll(returnLines);
    issueLineRepository.saveAll(issueLines.values());
    partRepository.saveAll(parts.values());
    BigDecimal total = returnLines.stream().map(InventoryReturnLine::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    savedReturn.setTotalAmount(total);
    returnRepository.save(savedReturn);

    List<InventoryIssueLine> allIssueLines = issueLineRepository.findByIssueIdOrderByCreatedAtAsc(issue.getId());
    boolean fullyReturned = allIssueLines.stream()
        .allMatch(line -> line.getReturnedQty().compareTo(line.getQuantity()) == 0);
    issue.setStatus(fullyReturned ? InventoryIssueStatus.FULLY_RETURNED : InventoryIssueStatus.PARTIAL_RETURNED);
    issueRepository.save(issue);
    createProjectCost(project, returnCode, request.returnDate(), total, true,
        "项目退料：原领料单 " + issue.getCode() + " · " + request.reason().trim());
    return toReturnResponse(savedReturn, issue, project, returnLines);
  }

  private Project requireExecutableProject(UUID id) {
    Project project = projectRepository.findById(id)
        .orElseThrow(() -> new BusinessException("项目不存在"));
    if (project.getApprovalStatus() != ProjectApprovalStatus.APPROVED) {
      throw new BusinessException("项目立项审批通过后才能领退料");
    }
    if (project.getStage() == ProjectStage.CLOSED) {
      throw new BusinessException("项目已关闭，不能领退料");
    }
    return project;
  }

  private void createProjectCost(
      Project project,
      String sourceNo,
      java.time.LocalDate incurredDate,
      BigDecimal costAmount,
      boolean reversal,
      String description
  ) {
    BigDecimal signedAmount = reversal ? costAmount.negate() : costAmount;
    costLedger.record(
        project.getId(),
        ProjectCostCategory.MATERIAL,
        ProjectCostSource.INVENTORY,
        sourceNo,
        description,
        signedAmount,
        incurredDate
    );
  }

  private Map<UUID, InventoryPart> lockParts(List<UUID> partIds) {
    Map<UUID, InventoryPart> parts = partIds.stream().distinct()
        .sorted(Comparator.comparing(UUID::toString))
        .map(id -> partRepository.findByIdForUpdate(id)
            .orElseThrow(() -> new BusinessException("物料不存在")))
        .collect(Collectors.toMap(InventoryPart::getId, Function.identity()));
    return parts;
  }

  private void validateUniqueParts(List<MaterialIssueLineRequest> lines) {
    Set<UUID> partIds = new HashSet<>();
    for (MaterialIssueLineRequest line : lines) {
      if (!partIds.add(line.partId())) {
        throw new BusinessException("同一物料不能重复出现在领料单中");
      }
    }
  }

  private Map<UUID, Project> projectMap(List<UUID> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    return projectRepository.findAllById(ids).stream()
        .collect(Collectors.toMap(Project::getId, Function.identity()));
  }

  private Map<UUID, List<InventoryIssueLine>> issueLinesByOrder(List<UUID> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    return issueLineRepository.findByIssueIdIn(ids).stream()
        .collect(Collectors.groupingBy(InventoryIssueLine::getIssueId));
  }

  private Map<UUID, List<InventoryReturnLine>> returnLinesByOrder(List<UUID> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    return returnLineRepository.findByReturnIdIn(ids).stream()
        .collect(Collectors.groupingBy(InventoryReturnLine::getReturnId));
  }

  private MaterialIssueResponse toIssueResponse(
      InventoryIssueOrder order,
      Project project,
      List<InventoryIssueLine> lines
  ) {
    return new MaterialIssueResponse(
        order.getId(),
        order.getCode(),
        order.getProjectId(),
        project == null ? null : project.getCode(),
        project == null ? null : project.getName(),
        order.getIssueDate(),
        order.getReceiverName(),
        order.getPurpose(),
        amount(order.getTotalAmount()),
        order.getStatus(),
        lines.stream().map(this::toIssueLineResponse).toList()
    );
  }

  private MaterialIssueLineResponse toIssueLineResponse(InventoryIssueLine line) {
    return new MaterialIssueLineResponse(
        line.getId(),
        line.getPartId(),
        line.getPartName(),
        line.getQuantity(),
        line.getReturnedQty(),
        line.getQuantity().subtract(line.getReturnedQty()),
        line.getUnitCost(),
        line.getAmount()
    );
  }

  private MaterialReturnResponse toReturnResponse(
      InventoryReturnOrder order,
      InventoryIssueOrder issue,
      Project project,
      List<InventoryReturnLine> lines
  ) {
    return new MaterialReturnResponse(
        order.getId(),
        order.getCode(),
        order.getIssueId(),
        issue == null ? null : issue.getCode(),
        order.getProjectId(),
        project == null ? null : project.getCode(),
        project == null ? null : project.getName(),
        order.getReturnDate(),
        order.getHandlerName(),
        order.getReason(),
        amount(order.getTotalAmount()),
        lines.stream().map(line -> new MaterialReturnLineResponse(
            line.getId(),
            line.getIssueLineId(),
            line.getPartId(),
            line.getPartName(),
            line.getQuantity(),
            line.getUnitCost(),
            line.getAmount()
        )).toList()
    );
  }

  private void saveMovement(
      UUID partId,
      StockMovementType type,
      BigDecimal quantity,
      BigDecimal unitCost,
      String sourceNo,
      String remark
  ) {
    BigDecimal cost = amount(unitCost);
    StockMovement movement = new StockMovement();
    movement.setPartId(partId);
    movement.setMovementType(type);
    movement.setQuantity(quantity);
    movement.setUnitCost(cost);
    movement.setAmount(signedAmount(type, quantity, cost));
    movement.setSourceNo(sourceNo);
    movement.setRemark(remark);
    movement.setOperatorName(currentName());
    movementRepository.save(movement);
  }

  private BigDecimal signedAmount(StockMovementType type, BigDecimal quantity, BigDecimal unitCost) {
    BigDecimal value = quantity.multiply(unitCost);
    return switch (type) {
      case OUTBOUND, SCRAP -> value.negate();
      default -> value;
    };
  }

  private BigDecimal toDelta(StockMovementType movementType, BigDecimal quantity) {
    return switch (movementType) {
      case INBOUND, RETURN, ADJUSTMENT, TRANSFER_IN -> quantity;
      case OUTBOUND, SCRAP, TRANSFER_OUT -> quantity.negate();
    };
  }

  private InventoryPartResponse toPartResponse(InventoryPart part) {
    return new InventoryPartResponse(
        part.getId(), part.getCode(), part.getName(), part.getModel(), part.getCategory(),
        part.getStockQty(), part.getSafetyQty(), part.getUnitCost(),
        amount(part.getStockQty()).multiply(amount(part.getUnitCost())), part.isLowStock()
    );
  }

  private List<InventoryPart> visibleParts() {
    Set<UUID> hiddenIds = deleteGovernanceService.hiddenIds("MATERIAL");
    return hiddenIds.isEmpty()
        ? partRepository.findAllByOrderByCreatedAtDesc()
        : partRepository.findAllVisible(hiddenIds);
  }

  private ReplenishmentSuggestionResponse toReplenishmentSuggestion(InventoryPart part, BigDecimal recentOutboundQty) {
    BigDecimal stock = amount(part.getStockQty());
    BigDecimal safety = amount(part.getSafetyQty());
    BigDecimal target = safety.max(recentOutboundQty);
    BigDecimal suggested = target.subtract(stock);
    if (suggested.compareTo(BigDecimal.ZERO) < 0) suggested = BigDecimal.ZERO;
    String priority = stock.compareTo(BigDecimal.ZERO) <= 0 ? "HIGH" : stock.compareTo(safety) < 0 ? "MEDIUM" : "LOW";
    String reason = stock.compareTo(safety) < 0
        ? "当前库存低于安全库存"
        : recentOutboundQty.compareTo(stock) > 0 ? "近30天消耗高于当前库存" : "库存充足";
    return new ReplenishmentSuggestionResponse(
        part.getId(), part.getCode(), part.getName(), part.getModel(), stock, safety,
        recentOutboundQty, suggested, reason, priority
    );
  }

  private int priorityRank(String priority) {
    return switch (priority) {
      case "HIGH" -> 0;
      case "MEDIUM" -> 1;
      default -> 2;
    };
  }

  private StockMovementResponse toMovementResponse(StockMovement movement, String partName) {
    return new StockMovementResponse(
        movement.getId(), movement.getPartId(), movement.getMovementType(), movement.getQuantity(),
        movement.getUnitCost(), movement.getAmount(),
        movement.getSourceNo(), movement.getRemark(), movement.getOperatorName(), movement.getCreatedAt(),
        partName
    );
  }

  private String currentName() {
    var authentication = org.springframework.security.core.context.SecurityContextHolder
        .getContext().getAuthentication();
    return authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal
        ? principal.displayName() : "系统";
  }

  private BigDecimal amount(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }
}
