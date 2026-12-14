alter table curriculum_plan_intermediate_title add column resolution varchar(120);
alter table curriculum_plan_intermediate_title
    add constraint ck_intermediate_title_resolution check (resolution is null or (length(trim(resolution)) > 0 and resolution !~ E'[\\r\\n]'));

create table intermediate_title_certificate_request (
    id bigserial primary key,
    version bigint not null default 0,
    student_id bigint not null references student(id),
    program_enrollment_id bigint not null references program_enrollment(id),
    intermediate_title_id bigint not null references curriculum_plan_intermediate_title(id),
    holder_full_name varchar(200) not null,
    title_name varchar(200) not null,
    requested_by_id bigint not null references person(id),
    requested_at timestamp not null,
    channel varchar(20) not null,
    status varchar(20) not null,
    certificate_id bigint,
    rejection_reason varchar(500),
    resolved_by_id bigint references person(id),
    resolved_at timestamp,
    constraint intermediate_title_certificate_request_channel_enum check (channel in ('STAFF', 'STUDENT')),
    constraint intermediate_title_certificate_request_status_enum check (status in ('APPROVED', 'PENDING', 'REJECTED')),
    constraint ck_intermediate_title_request_resolution check (
        (status = 'PENDING' and resolved_at is null and resolved_by_id is null)
        or (status <> 'PENDING' and resolved_at is not null and resolved_by_id is not null)),
    constraint ck_intermediate_title_request_rejection check ((status = 'REJECTED') = (rejection_reason is not null))
);

create index ix_intermediate_title_request_student on intermediate_title_certificate_request (student_id);
create index ix_intermediate_title_request_enrollment on intermediate_title_certificate_request (program_enrollment_id);
create index ix_intermediate_title_request_title on intermediate_title_certificate_request (intermediate_title_id);
create index ix_intermediate_title_request_requested_by on intermediate_title_certificate_request (requested_by_id);
create index ix_intermediate_title_request_resolved_by on intermediate_title_certificate_request (resolved_by_id) where resolved_by_id is not null;
create index ix_intermediate_title_request_pending on intermediate_title_certificate_request (requested_at, id) where status = 'PENDING';
create unique index uq_intermediate_title_request_open on intermediate_title_certificate_request (program_enrollment_id, intermediate_title_id) where status = 'PENDING';

create table intermediate_title_certificate (
    id bigserial primary key,
    version bigint not null default 0,
    code varchar(26) not null unique,
    request_id bigint not null references intermediate_title_certificate_request(id),
    program_enrollment_id bigint not null references program_enrollment(id),
    student_id bigint not null references student(id),
    intermediate_title_id bigint not null references curriculum_plan_intermediate_title(id),
    status varchar(20) not null,
    issued_at timestamp not null,
    issued_by_id bigint not null references person(id),
    snapshot jsonb not null,
    template_ref varchar(40) not null,
    render_engine_version varchar(20) not null,
    registry_number varchar(20),
    pdf_sha256 varchar(64) not null,
    revoked_at timestamp,
    revoked_by_id bigint references person(id),
    revocation_reason varchar(500),
    constraint intermediate_title_certificate_status_enum check (status in ('REVOKED', 'VALID')),
    constraint ck_intermediate_title_certificate_revocation check (
        (status = 'REVOKED') = (revoked_at is not null and revoked_by_id is not null and revocation_reason is not null))
);

alter table intermediate_title_certificate_request
    add constraint fk_intermediate_title_request_certificate foreign key (certificate_id) references intermediate_title_certificate(id);
create index ix_intermediate_title_request_certificate on intermediate_title_certificate_request (certificate_id) where certificate_id is not null;

create index ix_intermediate_title_certificate_enrollment on intermediate_title_certificate (program_enrollment_id);
create index ix_intermediate_title_certificate_student on intermediate_title_certificate (student_id);
create index ix_intermediate_title_certificate_request on intermediate_title_certificate (request_id);
create index ix_intermediate_title_certificate_title on intermediate_title_certificate (intermediate_title_id);
create index ix_intermediate_title_certificate_issued_by on intermediate_title_certificate (issued_by_id);
create index ix_intermediate_title_certificate_revoked_by on intermediate_title_certificate (revoked_by_id) where revoked_by_id is not null;
create unique index uq_intermediate_title_certificate_current on intermediate_title_certificate (program_enrollment_id, intermediate_title_id) where status = 'VALID';
create unique index uq_intermediate_title_certificate_registry_number on intermediate_title_certificate (registry_number) where registry_number is not null;

alter table verifiable_document drop constraint verifiable_document_document_type_enum;
alter table verifiable_document add constraint verifiable_document_document_type_enum check (document_type in (
    'GRADUATION_CERTIFICATE', 'REGULAR_STUDENT_CERTIFICATE', 'APPROVED_SUBJECTS_CERTIFICATE',
    'EXAM_REGISTRATION_CERTIFICATE', 'EXAM_CERTIFICATE', 'INTERMEDIATE_TITLE_CERTIFICATE'));

alter table document_debt_exception drop constraint document_debt_exception_document_type_enum;
alter table document_debt_exception add constraint document_debt_exception_document_type_enum check (document_type in (
    'GRADUATION_CERTIFICATE', 'REGULAR_STUDENT_CERTIFICATE', 'APPROVED_SUBJECTS_CERTIFICATE',
    'EXAM_REGISTRATION_CERTIFICATE', 'EXAM_CERTIFICATE', 'INTERMEDIATE_TITLE_CERTIFICATE'));

do $$
declare
    action_literals text;
    entity_type_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    select string_agg(distinct quote_literal(m[1]), ', ') into entity_type_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_entity_type' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''INTERMEDIATE_TITLE_CERT_REQUESTED'', ''INTERMEDIATE_TITLE_CERT_ISSUED'', ''INTERMEDIATE_TITLE_CERT_REJECTED'', ''INTERMEDIATE_TITLE_CERT_REVOKED'')) not valid';
    execute 'alter table audit_log drop constraint ck_audit_log_entity_type';
    execute 'alter table audit_log add constraint ck_audit_log_entity_type check (entity_type in (' || entity_type_literals
        || ', ''INTERMEDIATE_TITLE_CERTIFICATE_REQUEST'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
alter table audit_log validate constraint ck_audit_log_entity_type;

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('graduation.issue_intermediate_title_certificates', 'graduation', 'Ver los pedidos de certificado de título intermedio, aprobarlos (emite el certificado), rechazarlos, iniciarlos en nombre del alumno y revocar certificados emitidos', false, false);

insert into role_permission (role, permission_id)
select grants.role, permission.id
from (values
    ('DIRECTOR', 'graduation.issue_intermediate_title_certificates'),
    ('SUBDIRECTOR', 'graduation.issue_intermediate_title_certificates'),
    ('ADMINISTRATIVO', 'graduation.issue_intermediate_title_certificates')
) as grants (role, code)
join permission on permission.code = grants.code;
