alter table prospect_follow_up add column loss_reason varchar(30);
alter table prospect_follow_up add constraint prospect_follow_up_loss_reason_enum
    check (loss_reason in ('OTHER_INSTITUTION', 'NO_RESPONSE', 'SCHEDULE', 'COST', 'OTHER'));
alter table prospect_follow_up add constraint prospect_follow_up_loss_reason_stage
    check (loss_reason is null or stage = 'LOST') not valid;

alter table person_contact_note alter column author_person_id drop not null;

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''PROSPECT_APPLICATION_STARTED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table prospect_follow_up validate constraint prospect_follow_up_loss_reason_stage;
