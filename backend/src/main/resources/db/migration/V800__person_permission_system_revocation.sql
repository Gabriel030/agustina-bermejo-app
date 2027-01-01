alter table person_permission_extension
    drop constraint ck_person_permission_extension_revocation;

alter table person_permission_extension
    add constraint ck_person_permission_extension_revocation check (revoked_by is null or revoked_at is not null);
