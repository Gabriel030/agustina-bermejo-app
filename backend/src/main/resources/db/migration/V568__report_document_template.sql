alter table certificate_template drop constraint if exists certificate_template_document_type_enum;
alter table certificate_template
    add constraint certificate_template_document_type_enum check (document_type in
        ('REGULAR_STUDENT_CERTIFICATE', 'APPROVED_SUBJECTS_CERTIFICATE', 'EXAM_REGISTRATION_CERTIFICATE', 'EXAM_CERTIFICATE', 'REPORT'));

insert into certificate_template (document_type)
select 'REPORT'
where not exists (select 1 from certificate_template t where t.document_type = 'REPORT');

insert into certificate_template_version (template_id, version_number, status, institute_name, title, footer_legend,
                                          updated_at, published_at, published_by_name)
select t.id, 1, 'PUBLISHED', 'INSTITUTO AGUSTINA BERMEJO', 'REPORTE',
       'Reporte emitido digitalmente por el sistema del instituto.',
       now(), now(), 'Sistema'
from certificate_template t
where t.document_type = 'REPORT'
  and not exists (select 1 from certificate_template_version v where v.template_id = t.id);
