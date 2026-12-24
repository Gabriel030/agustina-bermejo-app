alter table intermediate_title_certificate_request add column partial_transcript_requested boolean not null default false;

create table intermediate_title_partial_transcript (
    id bigserial primary key,
    version bigint not null default 0,
    code varchar(26) not null unique,
    certificate_id bigint not null unique references intermediate_title_certificate(id),
    issued_at timestamp not null,
    issued_by_id bigint not null references person(id),
    snapshot jsonb not null,
    template_ref varchar(40) not null,
    render_engine_version varchar(20) not null,
    pdf_sha256 varchar(64) not null
);

create index ix_intermediate_title_partial_transcript_issued_by on intermediate_title_partial_transcript (issued_by_id);

alter table verifiable_document drop constraint verifiable_document_document_type_enum;
alter table verifiable_document add constraint verifiable_document_document_type_enum check (document_type in (
    'GRADUATION_CERTIFICATE', 'REGULAR_STUDENT_CERTIFICATE', 'APPROVED_SUBJECTS_CERTIFICATE',
    'EXAM_REGISTRATION_CERTIFICATE', 'EXAM_CERTIFICATE', 'INTERMEDIATE_TITLE_CERTIFICATE', 'PARTIAL_TRANSCRIPT'));

do $$
declare
    action_literals text;
begin
    select string_agg(distinct quote_literal(m[1]), ', ') into action_literals
    from pg_constraint c, regexp_matches(pg_get_constraintdef(c.oid), '''([A-Z_]+)''', 'g') as m
    where c.conname = 'ck_audit_log_action' and c.conrelid = 'audit_log'::regclass;
    execute 'alter table audit_log drop constraint ck_audit_log_action';
    execute 'alter table audit_log add constraint ck_audit_log_action check (action in (' || action_literals
        || ', ''PARTIAL_TRANSCRIPT_ISSUED'')) not valid';
end $$;

alter table audit_log validate constraint ck_audit_log_action;
