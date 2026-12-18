alter table if exists crm_quote_plans
    add column if not exists archived boolean not null default false;
update crm_quote_plans set archived = false where archived is null;
