-- 统一审批台账：来源类型/来源业务 ID，支持项目/报价/合同变更与 OA 共用一张表
ALTER TABLE oa_approval_requests ADD COLUMN source_type varchar(32);
ALTER TABLE oa_approval_requests ADD COLUMN source_id uuid;
CREATE INDEX IF NOT EXISTS idx_oa_approval_source ON oa_approval_requests (tenant_id, source_type, source_id);
