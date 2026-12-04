-- 固定资产处置审批：先申请、后审批、审批通过才执行处置与过账
ALTER TABLE fa_disposals ADD COLUMN status varchar(24) NOT NULL DEFAULT 'PENDING_APPROVAL';
ALTER TABLE fa_disposals ADD COLUMN applicant varchar(80);
ALTER TABLE fa_disposals ADD COLUMN approved_by varchar(80);
ALTER TABLE fa_disposals ADD COLUMN approved_at timestamptz;
ALTER TABLE fa_disposals ADD COLUMN approval_comment varchar(500);
