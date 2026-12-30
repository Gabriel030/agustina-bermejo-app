alter table plan_transition_batch
    add column returned_by_id bigint,
    add column returned_at timestamp,
    add column returned_notes varchar(1000);

alter table plan_transition_batch
    add constraint fk_plan_transition_batch_returned_by foreign key (returned_by_id) references person (id);

create index idx_plan_transition_batch_returned_by on plan_transition_batch (returned_by_id);

alter table plan_transition_batch add constraint ck_plan_transition_batch_return check (
    (returned_by_id is null) = (returned_at is null)
    and (returned_by_id is null) = (returned_notes is null));

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''PLAN_TRANSITION_BATCH_DECIDED'', ''PLAN_TRANSITION_POSTPONED'', ''PLAN_TRANSITION_BATCH_SUBMITTED'''
        || ', ''PLAN_TRANSITION_BATCH_RETURNED'', ''PLAN_TRANSITION_BATCH_APPROVED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;

update permission
set description = 'Aprobar o devolver con observaciones el mapeo entre dos planes y los lotes de pase de plan'
where code = 'academicstructure.resolution_apply';
