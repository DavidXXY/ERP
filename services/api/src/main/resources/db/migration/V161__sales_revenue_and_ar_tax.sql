-- 销售发货即确认收入/应收：订单税率、应收收入确认标记、退货销售价快照
ALTER TABLE sales_orders
  ADD COLUMN tax_rate numeric(5,2) NOT NULL DEFAULT 13;

ALTER TABLE fin_receivables
  ADD COLUMN revenue_recognized boolean NOT NULL DEFAULT false;

ALTER TABLE sales_return_lines
  ADD COLUMN unit_price numeric(14,2) NOT NULL DEFAULT 0;

ALTER TABLE sales_return_lines
  ADD COLUMN sales_amount numeric(14,2) NOT NULL DEFAULT 0;

COMMENT ON COLUMN sales_orders.tax_rate IS '销售订单税率（百分比，默认13）';
COMMENT ON COLUMN fin_receivables.revenue_recognized IS '收入是否已在业务发生时确认（true 时开票不再重复确认收入）';
COMMENT ON COLUMN sales_return_lines.unit_price IS '退货对应的销售单价（含税）';
COMMENT ON COLUMN sales_return_lines.sales_amount IS '退货含税销售额';
