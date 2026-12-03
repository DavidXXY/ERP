CREATE TABLE ai_knowledge_chunks (
    id UUID PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    content VARCHAR(8000) NOT NULL,
    source_type VARCHAR(40),
    source_no VARCHAR(120),
    tags VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(64),
    updated_by VARCHAR(64),
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_ai_knowledge_created_at ON ai_knowledge_chunks (created_at DESC);
