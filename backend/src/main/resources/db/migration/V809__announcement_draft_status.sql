alter table announcement drop constraint announcement_status_enum;

alter table announcement
    add constraint announcement_status_enum check (status in ('DRAFT', 'SCHEDULED', 'SENT')) not valid;

alter table announcement validate constraint announcement_status_enum;
