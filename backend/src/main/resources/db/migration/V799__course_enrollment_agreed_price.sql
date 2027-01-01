alter table course_enrollment
    add column agreed_price_version_id bigint references price_version (id);

alter table course_enrollment_application
    add column agreed_price_version_id bigint references price_version (id);

create index idx_course_enrollment_agreed_price_version
    on course_enrollment (agreed_price_version_id);

create index idx_course_enrollment_application_agreed_price_version
    on course_enrollment_application (agreed_price_version_id);

create temporary table course_edition_charged_price on commit drop as
select edition.id as academic_offering_cycle_id,
       (select candidate.id
        from price_version candidate
                 join price on price.id = candidate.price_id
        where price.fee_type = 'MONTHLY_INSTALLMENT'
          and candidate.status in ('SCHEDULED', 'EFFECTIVE', 'SUPERSEDED')
          and candidate.effective_from <= current_date
          and (price.academic_offering_cycle_id = edition.id
            or (price.academic_offering_cycle_id is null and price.course_id = edition.course_id))
        order by (price.academic_offering_cycle_id is not null) desc,
                 (candidate.effective_from <= least(coalesce(edition.start_date, current_date), current_date)) desc,
                 case when candidate.effective_from <= least(coalesce(edition.start_date, current_date), current_date)
                          then candidate.effective_from end desc,
                 candidate.effective_from,
                 candidate.decided_at desc,
                 candidate.id desc
        limit 1) as price_version_id
from academic_offering_cycle edition
where edition.course_id is not null;

update course_enrollment enrollment
set agreed_price_version_id = charged.price_version_id
from course_edition_charged_price charged
where charged.academic_offering_cycle_id = enrollment.academic_offering_cycle_id
  and (enrollment.status not in ('WAITLISTED', 'WAITLIST_EXPIRED') or enrollment.seat_held_until is not null);

update course_enrollment_application application
set agreed_price_version_id = charged.price_version_id
from course_edition_charged_price charged
where charged.academic_offering_cycle_id = application.academic_offering_cycle_id
  and application.cancelled_at is null
  and application.course_enrollment_id is null;

update course_enrollment_application application
set agreed_price_version_id = enrollment.agreed_price_version_id
from course_enrollment enrollment
where enrollment.id = application.course_enrollment_id;
