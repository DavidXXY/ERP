-- Administrator-managed AI configuration. One row per tenant; API key is encrypted by the entity converter.

CREATE TABLE IF NOT EXISTS sys_ai_settings (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id varchar(64) DEFAULT 'default' NOT NULL,
    enabled boolean DEFAULT false NOT NULL,
    base_url varchar(500),
    model varchar(120),
    api_key varchar(2048),
    timeout_seconds integer DEFAULT 30 NOT NULL,
    last_test_at timestamp with time zone,
    last_test_ok boolean,
    last_test_message varchar(500),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    created_by varchar(64),
    updated_by varchar(64),
    version bigint DEFAULT 0 NOT NULL,
    CONSTRAINT sys_ai_settings_pkey PRIMARY KEY (id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_sys_ai_settings_tenant
    ON sys_ai_settings (tenant_id);
