package com.company.ops.api.modules.inventory.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "inv_warehouse_stocks")
public class WarehouseStock extends BaseEntity {

  @Column(name = "warehouse_id", nullable = false) private UUID warehouseId;
  @Column(name = "part_id", nullable = false) private UUID partId;
  @Column(nullable = false, precision = 18, scale = 4) private BigDecimal qty = BigDecimal.ZERO;

  public UUID getWarehouseId() { return warehouseId; }
  public void setWarehouseId(UUID value) { warehouseId = value; }
  public UUID getPartId() { return partId; }
  public void setPartId(UUID value) { partId = value; }
  public BigDecimal getQty() { return qty; }
  public void setQty(BigDecimal value) { qty = value; }
}
