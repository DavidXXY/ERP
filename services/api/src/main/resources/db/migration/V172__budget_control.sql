-- 统一预算控制：按年度 + 范围（公司/部门/项目）+ 科目编制预算，审批通过时占用
CREATE TABLE fin_budgets (
    id uuid PRIMARY KEY,
    tenant_id varchar(64) NOT NULL,
    fiscal_year integer NOT NULL,
    scope_type varchar(24) NOT NULL,
    scope_id uuid NOT NULL,
    account_code varchar(32) NOT NULL,
    amount numeric(18, 2) NOT NULL DEFAULT 0,
    used_amount numeric(18, 2) NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(64),
    updated_by varchar(64),
    version bigint NOT NULL DEFAULT 0,
    CONSTRAINT uk_fin_budgets_scope UNIQUE (tenant_id, fiscal_year, scope_type, scope_id, account_code)
);
CREATE INDEX idx_fin_budgets_year ON fin_budgets (fiscal_year, scope_type);
