alter table institution add column approval_pending_validity_years integer not null default 5;
alter table institution add constraint ck_institution_approval_pending_validity
    check (approval_pending_validity_years between 1 and 20);
alter table subject_section_enrollment add column promotion_expired_on date;
