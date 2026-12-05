package com.company.ops.api.modules.inventory.service;

import static com.company.ops.api.common.util.MoneyUtils.amount;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.inventory.domain.InventoryPart;
import com.company.ops.api.modules.inventory.domain.StockMovement;
import com.company.ops.api.modules.inventory.domain.StockMovementType;
import com.company.ops.api.modules.inventory.domain.Warehouse;
import com.company.ops.api.modules.inventory.domain.WarehouseStock;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.SaveWarehouseRequest;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.TransferStockRequest;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.WarehouseResponse;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.WarehouseStockRow;
import com.company.ops.api.modules.inventory.repository.InventoryPartRepository;
import com.company.ops.api.modules.inventory.repository.StockMovementRepository;
import com.company.ops.api.modules.inventory.repository.WarehouseRepository;
import com.company.ops.api.modules.inventory.repository.WarehouseStockRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WarehouseService {

  private final WarehouseRepository warehouseRepository;
  private final WarehouseStockRepository stockRepository;
  private final InventoryPartRepository partRepository;
  private final StockMovementRepository movementRepository;

  public WarehouseService(WarehouseRepository warehouseRepository,
      WarehouseStockRepository stockRepository, InventoryPartRepository partRepository,
      StockMovementRepository movementRepository) {
    this.warehouseRepository = warehouseRepository;
    this.stockRepository = stockRepository;
    this.partRepository = partRepository;
    this.movementRepository = movementRepository;
  }

  @Transactional(readOnly = true)
  public List<WarehouseResponse> list() {
    return warehouseRepository.findAllByOrderByCodeAsc().stream().map(this::toResponse).toList();
  }

  @Transactional
  public WarehouseResponse save(UUID id, SaveWarehouseRequest request) {
    Warehouse warehouse = id == null ? new Warehouse()
        : warehouseRepository.findById(id).orElseThrow(() -> new BusinessException("仓库不存在"));
    String code = request.code().trim();
    boolean duplicated = id == null
        ? warehouseRepository.existsByCode(code)
        : warehouseRepository.existsByCodeAndIdNot(code, id);
    if (duplicated) {
      throw new BusinessException("仓库编码已存在");
    }
    warehouse.setCode(request.code().trim());
    warehouse.setName(request.name().trim());
    warehouse.setAddress(request.address());
    warehouse.setManager(request.manager());
    warehouse.setActive(request.active());
    return toResponse(warehouseRepository.save(warehouse));
  }

  @Transactional(readOnly = true)
  public List<WarehouseStockRow> stock(UUID warehouseId) {
    List<WarehouseStock> rows = stockRepository.findByWarehouseIdOrderByPartIdAsc(warehouseId);
    Map<UUID, InventoryPart> parts = partRepository.findAllById(
            rows.stream().map(WarehouseStock::getPartId).toList()).stream()
        .collect(Collectors.toMap(InventoryPart::getId, Function.identity()));
    return rows.stream().map(row -> {
      InventoryPart part = parts.get(row.getPartId());
      return new WarehouseStockRow(row.getPartId(), part == null ? null : part.getCode(),
          part == null ? null : part.getName(), row.getQty(), part == null ? null : part.getUnitCost());
    }).toList();
  }

  @Transactional
  public void transfer(TransferStockRequest request) {
    if (request.fromWarehouseId().equals(request.toWarehouseId())) {
      throw new BusinessException("调出仓库与调入仓库不能相同");
    }
    requireWarehouse(request.fromWarehouseId());
    requireWarehouse(request.toWarehouseId());
    if (!partRepository.existsById(request.partId())) {
      throw new BusinessException("物料不存在");
    }
    adjust(request.fromWarehouseId(), request.partId(), request.quantity().negate());
    adjust(request.toWarehouseId(), request.partId(), request.quantity());
    recordMovement(request.partId(), StockMovementType.TRANSFER_OUT, request.quantity(),
        "TRANSFER", request.remark());
    recordMovement(request.partId(), StockMovementType.TRANSFER_IN, request.quantity(),
        "TRANSFER", request.remark());
  }

  @Transactional
  public void adjust(UUID warehouseId, UUID partId, BigDecimal delta) {
    UUID resolved = warehouseId == null ? defaultWarehouse().getId() : warehouseId;
    WarehouseStock stock = stockRepository.findForUpdate(resolved, partId).orElseGet(() -> {
      WarehouseStock created = new WarehouseStock();
      created.setWarehouseId(resolved);
      created.setPartId(partId);
      created.setQty(BigDecimal.ZERO);
      return created;
    });
    BigDecimal next = stock.getQty().add(delta);
    if (next.compareTo(BigDecimal.ZERO) < 0) {
      throw new BusinessException("分仓库存不足");
    }
    stock.setQty(next);
    stockRepository.save(stock);
  }

  @Transactional
  public Warehouse defaultWarehouse() {
    return warehouseRepository.findByCode("DEFAULT").orElseGet(() -> {
      Warehouse warehouse = new Warehouse();
      warehouse.setCode("DEFAULT");
      warehouse.setName("默认仓库");
      warehouse.setActive(true);
      return warehouseRepository.save(warehouse);
    });
  }

  private void recordMovement(UUID partId, StockMovementType type, BigDecimal quantity,
      String sourceNo, String remark) {
    InventoryPart part = partRepository.findById(partId).orElse(null);
    StockMovement movement = new StockMovement();
    movement.setPartId(partId);
    movement.setMovementType(type);
    movement.setQuantity(quantity);
    movement.setUnitCost(part == null ? BigDecimal.ZERO : amount(part.getUnitCost()));
    movement.setAmount(quantity.multiply(movement.getUnitCost()));
    movement.setSourceNo(sourceNo);
    movement.setRemark(remark);
    movementRepository.save(movement);
  }

  private Warehouse requireWarehouse(UUID id) {
    return warehouseRepository.findById(id).orElseThrow(() -> new BusinessException("仓库不存在"));
  }

  private WarehouseResponse toResponse(Warehouse warehouse) {
    return new WarehouseResponse(warehouse.getId(), warehouse.getCode(), warehouse.getName(),
        warehouse.getAddress(), warehouse.getManager(), warehouse.isActive());
  }
}
