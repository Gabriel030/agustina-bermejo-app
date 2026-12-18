alter table subject add column regularity_validity_years integer;
alter table subject add column late_exam_allowed boolean not null default true;

alter table subject add constraint ck_subject_regularity_validity_years
    check (regularity_validity_years is null or regularity_validity_years between 1 and 20);
