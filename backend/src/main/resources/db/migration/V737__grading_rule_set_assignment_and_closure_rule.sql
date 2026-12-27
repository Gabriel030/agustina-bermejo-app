alter table subject add column grading_rule_set_id bigint;
alter table course_subject add column grading_rule_set_id bigint;
alter table subject_section add column grading_rule_set_id bigint;
alter table course_section add column grading_rule_set_id bigint;

alter table subject add constraint fk_subject_grading_rule_set foreign key (grading_rule_set_id) references grading_rule_set (id);
alter table course_subject add constraint fk_course_subject_grading_rule_set foreign key (grading_rule_set_id) references grading_rule_set (id);
alter table subject_section add constraint fk_subject_section_grading_rule_set foreign key (grading_rule_set_id) references grading_rule_set (id);
alter table course_section add constraint fk_course_section_grading_rule_set foreign key (grading_rule_set_id) references grading_rule_set (id);

create index idx_subject_grading_rule_set on subject (grading_rule_set_id) where grading_rule_set_id is not null;
create index idx_course_subject_grading_rule_set on course_subject (grading_rule_set_id) where grading_rule_set_id is not null;
create index idx_subject_section_grading_rule_set on subject_section (grading_rule_set_id) where grading_rule_set_id is not null;
create index idx_course_section_grading_rule_set on course_section (grading_rule_set_id) where grading_rule_set_id is not null;

alter table grading_rule_set_version add constraint fk_grading_rule_set_version_valid_from_cycle foreign key (valid_from_cycle_id) references term (id);
create index idx_grading_rule_set_version_valid_from_cycle on grading_rule_set_version (valid_from_cycle_id) where valid_from_cycle_id is not null;

alter table commission_closure_student add column grading_rule_set_version_id bigint;
alter table commission_closure_student add column applied_rule_position int;
alter table commission_closure_student add column applied_rule_name varchar(120);

alter table commission_closure_student add constraint fk_commission_closure_student_rule_set_version foreign key (grading_rule_set_version_id) references grading_rule_set_version (id);
alter table commission_closure_student add constraint ck_commission_closure_student_applied_rule check (
    (applied_rule_position is null and applied_rule_name is null)
    or (applied_rule_position >= 1 and applied_rule_name is not null));
create index idx_commission_closure_student_rule_set_version on commission_closure_student (grading_rule_set_version_id) where grading_rule_set_version_id is not null;

do $$
declare
    action_literals text;
    entity_type_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''GRADING_RULE_SET_ASSIGNMENT_CHANGED'')) not valid';

    select string_agg(distinct quote_literal(m[1]), ', ') into entity_type_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_entity_type' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''COURSE_SUBJECT'', ''PROGRAM_SECTION'', ''COURSE_SECTION'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table audit_log validate constraint ck_audit_log_entity_type;
