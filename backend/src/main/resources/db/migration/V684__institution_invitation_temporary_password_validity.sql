alter table institution add column invitation_temporary_password_validity_days integer not null default 7;
alter table institution add constraint ck_institution_invitation_temp_password_validity
    check (invitation_temporary_password_validity_days between 1 and 30);
