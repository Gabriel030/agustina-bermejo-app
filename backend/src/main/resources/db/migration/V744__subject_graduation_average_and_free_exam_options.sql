alter table subject add column if not exists excluded_from_graduation boolean not null default false;
alter table subject add column if not exists excluded_from_average boolean not null default false;
alter table subject add column if not exists free_exam_allowed boolean not null default false;
