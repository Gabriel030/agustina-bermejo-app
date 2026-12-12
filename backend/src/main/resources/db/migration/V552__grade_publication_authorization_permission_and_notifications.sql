insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('evaluation.authorize_grade_publication', 'evaluation', 'Autorizar o devolver las notas enviadas a autorización por los docentes', false, true);

insert into role_permission (role, permission_id)
select roles.role, permission.id
from permission, (values ('DIRECTOR'), ('SUBDIRECTOR')) as roles (role)
where permission.code = 'evaluation.authorize_grade_publication';

do $$
declare
    notification_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into notification_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'notification_type_enum' and c.conrelid = 'notification'::regclass;
    execute 'alter table notification drop constraint notification_type_enum';
    execute 'alter table notification add constraint notification_type_enum check (type in (' || notification_literals
        || ', ''GRADES_SUBMITTED_FOR_AUTHORIZATION'', ''GRADES_RETURNED'')) not valid';
end $$;

alter table notification validate constraint notification_type_enum;
