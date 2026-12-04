-- 历史已处理审批回填：项目/报价/合同变更的 APPROVED/REJECTED 记录补录到统一台账
INSERT INTO oa_approval_requests (id, tenant_id, code, approval_type, title, source_no, amount, status, applicant_name, approval_comment, processed_at, source_type, source_id, created_at, updated_at, created_by, updated_by, version)
SELECT gen_random_uuid(), p.tenant_id, p.code, 'PROJECT', p.name, p.code, p.contract_amount,
       CASE p.approval_status WHEN 'APPROVED' THEN 'APPROVED' WHEN 'REJECTED' THEN 'REJECTED' ELSE 'PENDING' END,
       p.manager_name, p.approval_comment, p.approved_at, 'PROJECT', p.id,
       p.created_at, p.updated_at, p.created_by, p.updated_by, 0
FROM project_projects p
WHERE p.approval_status IN ('APPROVED', 'REJECTED')
  AND NOT EXISTS (SELECT 1 FROM oa_approval_requests a
                  WHERE a.tenant_id = p.tenant_id AND a.source_type = 'PROJECT' AND a.source_id = p.id)
ON CONFLICT (tenant_id, code) DO NOTHING;

INSERT INTO oa_approval_requests (id, tenant_id, code, approval_type, title, source_no, amount, status, applicant_name, approval_comment, processed_at, source_type, source_id, created_at, updated_at, created_by, updated_by, version)
SELECT gen_random_uuid(), q.tenant_id, q.code, 'QUOTE', q.service_scope, q.code, q.amount,
       CASE q.status WHEN 'APPROVED' THEN 'APPROVED' WHEN 'REJECTED' THEN 'REJECTED' ELSE 'PENDING' END,
       q.created_by, NULL, q.updated_at, 'QUOTE', q.id,
       q.created_at, q.updated_at, q.created_by, q.updated_by, 0
FROM crm_quote_plans q
WHERE q.status IN ('APPROVED', 'REJECTED')
  AND NOT EXISTS (SELECT 1 FROM oa_approval_requests a
                  WHERE a.tenant_id = q.tenant_id AND a.source_type = 'QUOTE' AND a.source_id = q.id)
ON CONFLICT (tenant_id, code) DO NOTHING;

INSERT INTO oa_approval_requests (id, tenant_id, code, approval_type, title, source_no, amount, status, applicant_name, approval_comment, processed_at, source_type, source_id, created_at, updated_at, created_by, updated_by, version)
SELECT gen_random_uuid(), c.tenant_id, 'CHG-' || c.id, 'CONTRACT_CHANGE', '合同变更审批', c.contract_id::text, 0,
       CASE c.status WHEN 'APPROVED' THEN 'APPROVED' WHEN 'REJECTED' THEN 'REJECTED' ELSE 'PENDING' END,
       c.requested_by, c.approval_comment, c.approved_at, 'CONTRACT_CHANGE', c.id,
       c.created_at, c.updated_at, c.created_by, c.updated_by, 0
FROM crm_contract_changes c
WHERE c.status IN ('APPROVED', 'REJECTED')
  AND NOT EXISTS (SELECT 1 FROM oa_approval_requests a
                  WHERE a.tenant_id = c.tenant_id AND a.source_type = 'CONTRACT_CHANGE' AND a.source_id = c.id)
ON CONFLICT (tenant_id, code) DO NOTHING;
