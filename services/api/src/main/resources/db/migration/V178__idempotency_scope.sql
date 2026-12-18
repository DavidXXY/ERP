-- 幂等键按租户、请求方法和路径隔离，避免不同接口复用同一键时互相冲突。
ALTER TABLE idempotency_keys
    DROP CONSTRAINT IF EXISTS uk_idempotency_tenant_key;

ALTER TABLE idempotency_keys
    ADD CONSTRAINT uk_idempotency_scope UNIQUE (tenant_id, idem_key, method, path);
