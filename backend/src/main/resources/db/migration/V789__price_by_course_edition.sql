alter table price add column academic_offering_cycle_id bigint;

alter table price add constraint fk_price_academic_offering_cycle
    foreign key (academic_offering_cycle_id, course_id) references academic_offering_cycle (id, course_id);

alter table price drop constraint ck_price_single_offering;
alter table price add constraint ck_price_single_offering
    check (num_nonnulls(program_id, course_id) = 1 and (academic_offering_cycle_id is null or course_id is not null));

drop index uk_price_course_fee;
create unique index uk_price_course_fee on price (course_id, fee_type)
    where course_id is not null and academic_offering_cycle_id is null;
create unique index uk_price_edition_fee on price (academic_offering_cycle_id, fee_type)
    where academic_offering_cycle_id is not null;

create index idx_price_course on price (course_id);
create index idx_price_academic_offering_cycle on price (academic_offering_cycle_id, course_id);
