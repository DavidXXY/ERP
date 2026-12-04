CREATE TABLE IF NOT EXISTS idempotency_keys (
    id uuid PRIMARY KEY,
    tenant_id varchar(64) NOT NULL,
    idem_key varchar(128) NOT NULL,
    method varchar(10) NOT NULL,
    path varchar(500) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uk_idempotency_tenant_key UNIQUE (tenant_id, idem_key)
);

CREATE INDEX IF NOT EXISTS idx_idempotency_created ON idempotency_keys (created_at);
