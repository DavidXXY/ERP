package com.company.ops.api.modules.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public final class WarehouseDtos {
  private WarehouseDtos() {}

  public record SaveWarehouseRequest(
      @NotBlank @Size(max = 64) String code,
      @NotBlank @Size(max = 160) String name,
      @Size(max = 240) String address,
      @Size(max = 80) String manager,
      boolean active) {}

  public record WarehouseResponse(
      UUID id, String code, String name, String address, String manager, boolean active) {}

  public record WarehouseStockRow(
      UUID partId, String partCode, String partName, BigDecimal qty, BigDecimal unitCost) {}

  public record TransferStockRequest(
      @NotNull UUID partId,
      @NotNull UUID fromWarehouseId,
      @NotNull UUID toWarehouseId,
      @NotNull @DecimalMin("0.0001") BigDecimal quantity,
      @Size(max = 300) String remark) {}
}
