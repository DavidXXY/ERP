package com.company.ops.api.modules.sales.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnDefault;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "sales_return_lines")
public class SalesReturnLine extends BaseEntity {

  @Column(name = "return_id", nullable = false)
  private UUID returnId;

  @Column(name = "shipment_line_id", nullable = false)
  private UUID shipmentLineId;

  @Column(name = "part_id", nullable = false)
  private UUID partId;

  @Column(name = "part_name", nullable = false, length = 160)
  private String partName;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal quantity;

  @Column(name = "unit_cost", nullable = false, precision = 14, scale = 4)
  private BigDecimal unitCost;

  @Column(nullable = false, precision = 14, scale = 2)
  private BigDecimal amount;

  @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
  @ColumnDefault("0")
  private BigDecimal unitPrice = BigDecimal.ZERO;

  @Column(name = "sales_amount", nullable = false, precision = 14, scale = 2)
  @ColumnDefault("0")
  private BigDecimal salesAmount = BigDecimal.ZERO;

  public UUID getReturnId() { return returnId; }
  public void setReturnId(UUID returnId) { this.returnId = returnId; }
  public UUID getShipmentLineId() { return shipmentLineId; }
  public void setShipmentLineId(UUID shipmentLineId) { this.shipmentLineId = shipmentLineId; }
  public UUID getPartId() { return partId; }
  public void setPartId(UUID partId) { this.partId = partId; }
  public String getPartName() { return partName; }
  public void setPartName(String partName) { this.partName = partName; }
  public BigDecimal getQuantity() { return quantity; }
  public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
  public BigDecimal getUnitCost() { return unitCost; }
  public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
  public BigDecimal getAmount() { return amount; }
  public void setAmount(BigDecimal amount) { this.amount = amount; }
  public BigDecimal getUnitPrice() { return unitPrice; }
  public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
  public BigDecimal getSalesAmount() { return salesAmount; }
  public void setSalesAmount(BigDecimal salesAmount) { this.salesAmount = salesAmount; }
}
