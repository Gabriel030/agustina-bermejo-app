package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface CohortRetentionRepository extends JpaRepository<ProgramEnrollment, Long> {

    @Query(value = """
            with closed_terms as (
                select id, start_date from term
                where end_date < :now
                order by end_date desc
                limit 2
            ),
            window_start as (
                select case when count(*) = 2 then min(start_date) end as started_at from closed_terms
            ),
            classified as (
                select pe.id,
                       pe.program_cohort_id,
                       person.legacy_file is not null as imported,
                       plan.total_years as planned_years,
                       pe.status = 'COMPLETED' or exists (
                           select 1 from subject_section_enrollment sse
                           where sse.program_enrollment_id = pe.id
                             and sse.status in ('ENROLLED', 'IN_PROGRESS', 'REGULAR', 'APPROVAL_PENDING', 'APPROVED', 'FAILED')
                       ) as started_coursework,
                       pe.status = 'COMPLETED' or (
                           select count(distinct ss_done.subject_id)
                           from subject_section_enrollment sse_done
                           join subject_section ss_done on ss_done.id = sse_done.program_section_id
                           where sse_done.program_enrollment_id = pe.id and sse_done.status = 'APPROVED'
                       ) * 2 >= (
                           select count(*) from program_subject ps
                           where ps.plan_id = pe.plan_id and ps.category in ('MANDATORY', 'ADDITIONAL_MANDATORY')
                       ) and exists (
                           select 1 from program_subject ps where ps.plan_id = pe.plan_id and ps.category in ('MANDATORY', 'ADDITIONAL_MANDATORY')
                       ) as reached_halfway,
                       case when pe.status = 'COMPLETED' and pe.enrollment_date is not null and pe.completion_date is not null
                            then extract(epoch from (pe.completion_date - pe.enrollment_date)) / 2629746.0 end as months_to_graduation,
                       case
                           when pe.status = 'COMPLETED' then 'GRADUATED'
                           when s.withdrawal_reason = 'ABANDONO' then 'DROPPED_OUT'
                           when pe.status = 'WITHDRAWN' then 'OTHER_WITHDRAWN'
                           when pe.status = 'ENROLLED'
                                and window_start.started_at is not null
                                and cohort.cursada_start <= cast(window_start.started_at as date)
                                and not exists (
                                    select 1
                                    from subject_section_enrollment sse
                                    join subject_section ss on ss.id = sse.program_section_id
                                    join term t on t.id = ss.term_id
                                    where sse.program_enrollment_id = pe.id
                                      and sse.status in (:activeStatuses)
                                      and (t.end_date >= :now or t.id in (select id from closed_terms))
                                ) then 'DROPPED_OUT'
                           else 'ACTIVE'
                       end as outcome
                from program_enrollment pe
                join program_cohort cohort on cohort.id = pe.program_cohort_id
                join student s on s.id = pe.student_id
                join person on person.id = s.person_id
                join curriculum_plan plan on plan.id = pe.plan_id
                cross join window_start
                where (cast(:programId as bigint) is null or pe.program_id = :programId)
            )
            select cohort.id as cohortId,
                   cohort.code as cohortCode,
                   program.id as programId,
                   program.name as programName,
                   count(*) as enrolled,
                   count(*) filter (where classified.outcome = 'ACTIVE') as active,
                   count(*) filter (where classified.outcome = 'GRADUATED') as graduated,
                   count(*) filter (where classified.outcome = 'DROPPED_OUT') as droppedOut,
                   count(*) filter (where classified.outcome = 'OTHER_WITHDRAWN') as otherWithdrawn,
                   cast(round(cast(avg(classified.months_to_graduation) as numeric), 1) as double precision) as averageMonthsToGraduation,
                   cast(round(cast(percentile_cont(0.5) within group (order by classified.months_to_graduation) as numeric), 1) as double precision) as medianMonthsToGraduation,
                   cast(round(cast(percentile_cont(0.25) within group (order by classified.months_to_graduation) as numeric), 1) as double precision) as p25MonthsToGraduation,
                   cast(round(cast(percentile_cont(0.75) within group (order by classified.months_to_graduation) as numeric), 1) as double precision) as p75MonthsToGraduation,
                   max(classified.planned_years) as plannedYears,
                   count(*) filter (where classified.started_coursework) as startedCoursework,
                   count(*) filter (where classified.reached_halfway) as reachedHalfway,
                   bool_or(classified.imported) as includesImportedData
            from classified
            join program_cohort cohort on cohort.id = classified.program_cohort_id
            join program on program.id = cohort.program_id
            group by cohort.id, cohort.code, program.id, program.name, cohort.cursada_start
            order by cohort.cursada_start desc nulls last, cohort.id desc
            """, nativeQuery = true)
    List<CohortRetentionRow> findCohortRetention(@Param("now") LocalDateTime now,
                                                 @Param("activeStatuses") Collection<String> activeStatuses,
                                                 @Param("programId") Long programId);
}
