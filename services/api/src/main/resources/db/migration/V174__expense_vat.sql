-- 费用报销：进项税拆分
ALTER TABLE oa_expense_claim_lines ADD COLUMN tax_rate numeric(5, 2);
ALTER TABLE oa_expense_claim_lines ADD COLUMN tax_amount numeric(14, 2) NOT NULL DEFAULT 0;
