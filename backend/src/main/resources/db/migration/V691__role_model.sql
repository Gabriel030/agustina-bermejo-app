alter table role
    add column label varchar(60),
    add column system boolean not null default false,
    add column staff boolean not null default false,
    add column teaches boolean not null default false,
    add column admits_preceptor_assignment boolean not null default false,
    add column assignable_as_owner boolean not null default false,
    add column money_access varchar(12) not null default 'NONE',
    add column display_order integer not null default 0,
    add column version bigint not null default 0;

update role
set label = traits.label,
    system = traits.system,
    staff = traits.staff,
    teaches = traits.teaches,
    admits_preceptor_assignment = traits.admits_preceptor_assignment,
    assignable_as_owner = traits.assignable_as_owner,
    money_access = traits.money_access,
    display_order = traits.display_order
from (values
    ('DIRECTOR', 'Director', true, true, false, false, true, 'FINANCE', 1),
    ('SUBDIRECTOR', 'Subdirector', false, true, false, false, true, 'FINANCE', 2),
    ('ADMINISTRATIVO', 'Administrativo', false, true, false, false, true, 'FINANCE', 3),
    ('PRECEPTOR', 'Preceptor', false, true, false, true, true, 'OPERATIONAL', 4),
    ('DOCENTE', 'Docente', false, true, true, false, false, 'NONE', 5),
    ('ALUMNO', 'Alumno', true, false, false, false, false, 'NONE', 6),
    ('PLATFORM_ADMIN', 'Plataforma', true, false, false, false, false, 'NONE', 7)
) as traits (name, label, system, staff, teaches, admits_preceptor_assignment, assignable_as_owner, money_access, display_order)
where role.name = traits.name;

update role set label = name where label is null;

alter table role
    alter column label set not null,
    add constraint ck_role_money_access check (money_access in ('NONE', 'OPERATIONAL', 'FINANCE'));

alter table role_permission add column role_id bigint;

update role_permission
set role_id = role.id
from role
where role.name = role_permission.role;

do $$
declare
    orphan_roles text;
begin
    select string_agg(distinct role, ', ') into orphan_roles
    from role_permission
    where role_id is null;
    if orphan_roles is not null then
        raise exception 'role_permission tiene filas sin rol en la tabla role: %', orphan_roles;
    end if;
end $$;

alter table role_permission
    add constraint fk_role_permission_role foreign key (role_id) references role (id) on delete cascade,
    add constraint uk_role_permission_role_id unique (role_id, permission_id);

create table role_manages (
    actor_role_id bigint not null,
    target_role_id bigint not null,
    primary key (actor_role_id, target_role_id),
    constraint fk_role_manages_actor foreign key (actor_role_id) references role (id) on delete cascade,
    constraint fk_role_manages_target foreign key (target_role_id) references role (id) on delete cascade
);

insert into role_manages (actor_role_id, target_role_id)
select actor.id, target.id
from (values
    ('ADMINISTRATIVO', 'DOCENTE'),
    ('ADMINISTRATIVO', 'PRECEPTOR'),
    ('SUBDIRECTOR', 'DOCENTE'),
    ('SUBDIRECTOR', 'PRECEPTOR'),
    ('DIRECTOR', 'DOCENTE'),
    ('DIRECTOR', 'PRECEPTOR'),
    ('DIRECTOR', 'ADMINISTRATIVO'),
    ('DIRECTOR', 'SUBDIRECTOR')
) as grants (actor_name, target_name)
join role actor on actor.name = grants.actor_name
join role target on target.name = grants.target_name;

create table role_base_permission (
    role_id bigint not null,
    permission_id bigint not null,
    primary key (role_id, permission_id),
    constraint fk_role_base_permission_role foreign key (role_id) references role (id) on delete cascade,
    constraint fk_role_base_permission_permission foreign key (permission_id) references permission (id) on delete cascade
);

insert into role_base_permission (role_id, permission_id)
select role_id, permission_id
from role_permission;

alter table audit_log alter column actor_role type varchar(50);
alter table audit_log_archive alter column actor_role type varchar(50);

create function role_permission_fill_role_id() returns trigger as $$
begin
    if new.role_id is null then
        new.role_id := (select id from role where name = new.role);
    end if;
    return new;
end;
$$ language plpgsql;

create trigger trg_role_permission_fill_role_id
    before insert or update of role on role_permission
    for each row execute function role_permission_fill_role_id();

create index idx_role_manages_target_role on role_manages (target_role_id);
create index idx_role_base_permission_permission on role_base_permission (permission_id);
