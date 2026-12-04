-- 盘点复盘与差异审批：差异金额超过阈值的盘点单需复盘确认后才能过账
ALTER TABLE inventory_stocktakes ADD COLUMN counted_by varchar(80);
ALTER TABLE inventory_stocktakes ADD COLUMN counted_at timestamptz;
ALTER TABLE inventory_stocktakes ADD COLUMN reviewed_by varchar(80);
ALTER TABLE inventory_stocktakes ADD COLUMN reviewed_at timestamptz;
ALTER TABLE inventory_stocktakes ADD COLUMN review_comment varchar(500);
ALTER TABLE inventory_stocktakes ADD COLUMN difference_value numeric(18,2) DEFAULT 0;
ALTER TABLE inventory_stocktakes ADD COLUMN requires_review boolean NOT NULL DEFAULT false;
