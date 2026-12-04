package com.company.ops.api.modules.inventory.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.modules.inventory.domain.Warehouse;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.SaveWarehouseRequest;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.TransferStockRequest;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.WarehouseResponse;
import com.company.ops.api.modules.inventory.dto.WarehouseDtos.WarehouseStockRow;
import com.company.ops.api.modules.inventory.service.WarehouseService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/warehouses")
public class WarehouseController {

  private final WarehouseService warehouseService;

  public WarehouseController(WarehouseService warehouseService) {
    this.warehouseService = warehouseService;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('inventory:view')")
  public ApiResponse<List<WarehouseResponse>> list() {
    return ApiResponse.ok(warehouseService.list());
  }

  @PostMapping
  @PreAuthorize("hasAuthority('inventory:manage')")
  public ApiResponse<WarehouseResponse> create(@Valid @RequestBody SaveWarehouseRequest request) {
    return ApiResponse.ok(warehouseService.save(null, request));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAuthority('inventory:manage')")
  public ApiResponse<WarehouseResponse> update(@PathVariable UUID id,
      @Valid @RequestBody SaveWarehouseRequest request) {
    return ApiResponse.ok(warehouseService.save(id, request));
  }

  @GetMapping("/{id}/stock")
  @PreAuthorize("hasAuthority('inventory:view')")
  public ApiResponse<List<WarehouseStockRow>> stock(@PathVariable UUID id) {
    return ApiResponse.ok(warehouseService.stock(id));
  }

  @GetMapping("/default")
  @PreAuthorize("hasAuthority('inventory:view')")
  public ApiResponse<WarehouseResponse> defaultWarehouse() {
    Warehouse warehouse = warehouseService.defaultWarehouse();
    return ApiResponse.ok(new WarehouseResponse(warehouse.getId(), warehouse.getCode(),
        warehouse.getName(), warehouse.getAddress(), warehouse.getManager(), warehouse.isActive()));
  }

  @PostMapping("/transfer")
  @PreAuthorize("hasAuthority('inventory:manage')")
  public ApiResponse<Void> transfer(@Valid @RequestBody TransferStockRequest request) {
    warehouseService.transfer(request);
    return ApiResponse.ok(null);
  }
}
