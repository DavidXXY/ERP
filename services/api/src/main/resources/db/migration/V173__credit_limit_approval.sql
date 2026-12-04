-- 信用额度调整审批：额度/冻结变更先申请，审批通过后生效
CREATE TABLE crm_credit_limit_requests (
    id uuid PRIMARY KEY,
    tenant_id varchar(64) NOT NULL,
    customer_id uuid NOT NULL,
    old_credit_limit numeric(18, 2),
    new_credit_limit numeric(18, 2) NOT NULL,
    old_blocked boolean NOT NULL DEFAULT false,
    new_blocked boolean NOT NULL DEFAULT false,
    reason varchar(500),
    status varchar(24) NOT NULL DEFAULT 'PENDING_APPROVAL',
    applicant varchar(80),
    approved_by varchar(80),
    approved_at timestamptz,
    approval_comment varchar(500),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(64),
    updated_by varchar(64),
    version bigint NOT NULL DEFAULT 0
);
CREATE INDEX idx_credit_limit_requests_customer ON crm_credit_limit_requests (customer_id, status);
