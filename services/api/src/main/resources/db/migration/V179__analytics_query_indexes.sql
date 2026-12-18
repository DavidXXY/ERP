-- 分析、预算校验和银行匹配使用的租户复合索引。
CREATE INDEX IF NOT EXISTS idx_fin_receivables_tenant_org_invoice
    ON fin_receivables (tenant_id, organization_id, invoice_date);
CREATE INDEX IF NOT EXISTS idx_fin_receivables_tenant_due
    ON fin_receivables (tenant_id, due_date);
CREATE INDEX IF NOT EXISTS idx_fin_payables_tenant_org_due
    ON fin_procurement_payables (tenant_id, organization_id, due_date);
CREATE INDEX IF NOT EXISTS idx_supplier_invoices_tenant_invoice_date
    ON procurement_supplier_invoices (tenant_id, invoice_date);
CREATE INDEX IF NOT EXISTS idx_bank_lines_tenant_match
    ON biz_bank_statement_lines (tenant_id, matched_biz_type, matched_biz_id, reconciliation_status);
CREATE INDEX IF NOT EXISTS idx_purchase_requests_tenant_project_status
    ON procurement_purchase_requests (tenant_id, project_id, status, approval_status);
CREATE INDEX IF NOT EXISTS idx_inquiry_requests_tenant_request_inquiry
    ON procurement_inquiry_requests (tenant_id, request_id, inquiry_id);
CREATE INDEX IF NOT EXISTS idx_crm_follow_ups_tenant_type_time
    ON crm_follow_ups (tenant_id, type, followed_at);
