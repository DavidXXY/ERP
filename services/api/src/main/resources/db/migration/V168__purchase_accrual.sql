-- 采购暂估入库（GR/IR）：月末对已质检合格但尚未开票的到货计提暂估，发票审核时冲回

CREATE TABLE procurement_accruals (
  id uuid PRIMARY KEY,
  tenant_id varchar(64) NOT NULL,
  period varchar(7) NOT NULL,
  receipt_id uuid NOT NULL,
  order_id uuid NOT NULL,
  supplier_id uuid,
  part_id uuid,
  quantity numeric(18,4) NOT NULL,
  unit_price numeric(18,4) NOT NULL,
  amount numeric(18,2) NOT NULL,
  status varchar(16) NOT NULL DEFAULT 'ACCRUED',
  voucher_id uuid,
  reversal_voucher_id uuid,
  reversed_at timestamptz,
  created_at timestamptz NOT NULL,
  updated_at timestamptz NOT NULL,
  created_by varchar(64),
  updated_by varchar(64),
  version bigint NOT NULL DEFAULT 0,
  CONSTRAINT uk_procurement_accrual UNIQUE (tenant_id, period, receipt_id)
);

CREATE INDEX idx_procurement_accrual_period ON procurement_accruals (tenant_id, period, status);
CREATE INDEX idx_procurement_accrual_receipt ON procurement_accruals (tenant_id, receipt_id, status);
