create table suppressed_email_address (
    id bigserial primary key,
    email varchar(320) not null,
    reason varchar(30) not null,
    suppressed_at timestamp with time zone not null,
    constraint suppressed_email_address_reason_enum check (reason in ('BLOCKED', 'DELIVERED', 'HARD_BOUNCE', 'IGNORED', 'INVALID_ADDRESS', 'PROVIDER_ERROR', 'SPAM_COMPLAINT')),
    constraint suppressed_email_address_email_lowercase check (email = lower(email)),
    constraint uq_suppressed_email_address_email unique (email)
);

alter table broadcast_recipient drop constraint broadcast_recipient_exclusion_reason_check;
alter table broadcast_recipient add constraint broadcast_recipient_exclusion_reason_enum
    check (exclusion_reason in ('NO_VERIFIED_EMAIL', 'OPTED_OUT', 'NO_CONSENT', 'NO_VALID_PHONE', 'NO_CHANNEL_ADDRESS', 'MISSING_TEMPLATE_VARIABLE', 'SUPPRESSED_HARD_BOUNCE'));
