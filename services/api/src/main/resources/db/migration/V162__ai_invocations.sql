-- AI 调用审计：只记录调用元数据，不保存证书原文或模型输出，避免把敏感信息落库

CREATE TABLE IF NOT EXISTS ai_invocations (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id varchar(64) DEFAULT 'default' NOT NULL,
    scene varchar(40) NOT NULL,
    model varchar(80),
    input_chars integer DEFAULT 0 NOT NULL,
    output_chars integer DEFAULT 0 NOT NULL,
    latency_ms bigint DEFAULT 0 NOT NULL,
    success boolean DEFAULT false NOT NULL,
    error_message varchar(500),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    created_by varchar(64),
    updated_by varchar(64),
    version bigint DEFAULT 0 NOT NULL,
    CONSTRAINT ai_invocations_pkey PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_ai_invocations_scene_created
    ON ai_invocations (scene, created_at DESC);
