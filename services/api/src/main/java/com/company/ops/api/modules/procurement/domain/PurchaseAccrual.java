package com.company.ops.api.modules.procurement.domain;

import com.company.ops.api.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/** 采购暂估入库记录：一张到货单在某个会计期间只暂估一次。 */
@Entity
@Table(name = "procurement_accruals")
public class PurchaseAccrual extends BaseEntity {
  @Column(nullable = false, length = 7) private String period;
  @Column(name = "receipt_id", nullable = false) private UUID receiptId;
  @Column(name = "order_id", nullable = false) private UUID orderId;
  @Column(name = "supplier_id") private UUID supplierId;
  @Column(name = "part_id") private UUID partId;
  @Column(nullable = false) private BigDecimal quantity;
  @Column(name = "unit_price", nullable = false) private BigDecimal unitPrice;
  @Column(nullable = false) private BigDecimal amount;
  @Column(nullable = false, length = 16) private String status = "ACCRUED";
  @Column(name = "voucher_id") private UUID voucherId;
  @Column(name = "reversal_voucher_id") private UUID reversalVoucherId;
  @Column(name = "reversed_at") private OffsetDateTime reversedAt;

  public String getPeriod() { return period; }
  public void setPeriod(String value) { period = value; }
  public UUID getReceiptId() { return receiptId; }
  public void setReceiptId(UUID value) { receiptId = value; }
  public UUID getOrderId() { return orderId; }
  public void setOrderId(UUID value) { orderId = value; }
  public UUID getSupplierId() { return supplierId; }
  public void setSupplierId(UUID value) { supplierId = value; }
  public UUID getPartId() { return partId; }
  public void setPartId(UUID value) { partId = value; }
  public BigDecimal getQuantity() { return quantity; }
  public void setQuantity(BigDecimal value) { quantity = value; }
  public BigDecimal getUnitPrice() { return unitPrice; }
  public void setUnitPrice(BigDecimal value) { unitPrice = value; }
  public BigDecimal getAmount() { return amount; }
  public void setAmount(BigDecimal value) { amount = value; }
  public String getStatus() { return status; }
  public void setStatus(String value) { status = value; }
  public UUID getVoucherId() { return voucherId; }
  public void setVoucherId(UUID value) { voucherId = value; }
  public UUID getReversalVoucherId() { return reversalVoucherId; }
  public void setReversalVoucherId(UUID value) { reversalVoucherId = value; }
  public OffsetDateTime getReversedAt() { return reversedAt; }
  public void setReversedAt(OffsetDateTime value) { reversedAt = value; }
}
