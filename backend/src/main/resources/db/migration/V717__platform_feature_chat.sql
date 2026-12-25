alter table platform_feature drop constraint platform_feature_code_enum;
alter table platform_feature
    add constraint platform_feature_code_enum check (code in ('ANALYTICS', 'BILLING', 'BILLING_NOTIFICATIONS', 'CHAT', 'CRM', 'EXTERNAL_BILLING', 'FISCAL_INVOICING', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY'));

alter table feature_change_log drop constraint feature_change_log_code_enum;
alter table feature_change_log
    add constraint feature_change_log_code_enum check (code in ('ANALYTICS', 'BILLING', 'BILLING_NOTIFICATIONS', 'CHAT', 'CRM', 'EXTERNAL_BILLING', 'FISCAL_INVOICING', 'PAYMENT_METHOD_BANK_TRANSFER', 'PAYMENT_METHOD_CASH', 'PAYMENT_METHOD_GATEWAY'));

insert into platform_feature (code, enabled, mode, version, updated_at) values
    ('CHAT', true, null, 0, now());
