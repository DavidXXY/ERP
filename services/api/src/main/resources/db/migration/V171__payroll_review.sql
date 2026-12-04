-- 薪酬三段式：核算 -> 复核 -> 发放
ALTER TABLE payroll_runs ADD COLUMN reviewed_by varchar(80);
ALTER TABLE payroll_runs ADD COLUMN reviewed_at timestamptz;
ALTER TABLE payroll_runs ADD COLUMN review_comment varchar(500);
ALTER TABLE payroll_runs ADD COLUMN paid_at timestamptz;
