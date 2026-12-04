-- 多仓库：仓库主数据 + 分仓库存 + 领料单仓库
CREATE TABLE inv_warehouses (
    id uuid PRIMARY KEY,
    tenant_id varchar(64) NOT NULL,
    code varchar(64) NOT NULL,
    name varchar(160) NOT NULL,
    address varchar(240),
    manager varchar(80),
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(64),
    updated_by varchar(64),
    version bigint NOT NULL DEFAULT 0,
    CONSTRAINT uk_inv_warehouse_code UNIQUE (tenant_id, code)
);

CREATE TABLE inv_warehouse_stocks (
    id uuid PRIMARY KEY,
    tenant_id varchar(64) NOT NULL,
    warehouse_id uuid NOT NULL,
    part_id uuid NOT NULL,
    qty numeric(18, 4) NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(64),
    updated_by varchar(64),
    version bigint NOT NULL DEFAULT 0,
    CONSTRAINT uk_inv_warehouse_stock UNIQUE (tenant_id, warehouse_id, part_id)
);

ALTER TABLE inventory_issue_orders ADD COLUMN warehouse_id uuid;
