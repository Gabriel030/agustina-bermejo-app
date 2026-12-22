alter table discount_offer
    add column grant_failure_code varchar(100),
    add column grant_failure_message varchar(500),
    add column student_discount_id bigint,
    add column authorization_request_id bigint;

alter table discount_offer alter column status type varchar(30);
alter table discount_offer drop constraint discount_offer_status_enum;
alter table discount_offer add constraint discount_offer_status_enum
    check (status in ('REQUESTED', 'APPROVED', 'REJECTED', 'EXPIRED', 'CANCELLED', 'GRANTED', 'GRANT_FAILED', 'AWAITING_AUTHORIZATION'));
alter table discount_offer add constraint discount_offer_granted_has_discount
    check (status <> 'GRANTED' or student_discount_id is not null);
alter table discount_offer add constraint discount_offer_failed_has_failure
    check (status <> 'GRANT_FAILED' or (grant_failure_code is not null and grant_failure_message is not null));
alter table discount_offer add constraint discount_offer_awaiting_has_request
    check (status <> 'AWAITING_AUTHORIZATION' or authorization_request_id is not null);

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''DISCOUNT_OFFER_GRANTED'', ''DISCOUNT_OFFER_GRANT_FAILED'', ''DISCOUNT_OFFER_AWAITING_AUTHORIZATION'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
