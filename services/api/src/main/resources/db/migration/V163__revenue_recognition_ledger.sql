-- 收入确认台账：统一销售发货、销售退货与合同里程碑，按合同防重/防超

ALTER TABLE fin_revenue_recognitions
  ADD COLUMN source_type varchar(32),
  ADD COLUMN source_id uuid,
  ADD COLUMN source_no varchar(64),
  ADD COLUMN gross_amount numeric(14,2),
  ADD COLUMN tax_amount numeric(14,2) DEFAULT 0,
  ADD COLUMN tax_rate numeric(5,2);

ALTER TABLE fin_revenue_recognitions ALTER COLUMN contract_id DROP NOT NULL;

UPDATE fin_revenue_recognitions
SET source_type = 'CONTRACT_MILESTONE',
    source_id = milestone_id,
    source_no = code,
    gross_amount = amount,
    tax_amount = 0
WHERE source_type IS NULL;

CREATE UNIQUE INDEX uk_fin_revenue_recognitions_source
  ON fin_revenue_recognitions (tenant_id, source_type, source_id)
  WHERE source_id IS NOT NULL;
