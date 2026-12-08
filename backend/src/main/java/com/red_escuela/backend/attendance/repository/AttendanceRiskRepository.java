package com.red_escuela.backend.attendance.repository;

import com.red_escuela.backend.attendance.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface AttendanceRiskRepository extends JpaRepository<Attendance, Long> {

    String RISKY_ENROLLMENTS = """
            with risky as (
                select e.id as enrollment_id,
                       e.student_id as student_id,
                       e.program_section_id as section_id,
                       pe.program_id as program_id,
                       count(*) filter (where a.status in (:absenceStatuses)) as absences,
                       count(*) as total,
                       max(a.class_date) as last_class_date,
                       round(count(*) filter (where a.status in (:absenceStatuses))::numeric / count(*), 6)
                           >= ss.max_absence_percentage * :nearLimitShare as near_limit,
                       round(count(*) filter (where a.status in (:absenceStatuses))::numeric / count(*), 6)
                           > ss.max_absence_percentage as free
                from subject_section_enrollment e
                join subject_section ss on ss.id = e.program_section_id
                join program_enrollment pe on pe.id = e.program_enrollment_id
                join attendance a on a.program_section_enrollment_id = e.id
                where e.status in (:enrollmentStatuses)
                  and pe.status = 'ENROLLED'
                  and ss.max_absence_percentage is not null
                  and (cast(:programId as bigint) is null or pe.program_id = :programId)
                  and (cast(:termId as bigint) is null or ss.term_id = :termId)
                  and (:unrestricted = true or ss.id in (:subjectSectionIds) or pe.program_cohort_id in (:programCohortIds))
                  and not exists (select 1 from class_session cs
                                  where cs.program_section_id = ss.id
                                    and cs.class_date = a.class_date
                                    and cs.status = 'CANCELED')
                group by e.id, e.student_id, e.program_section_id, pe.program_id, ss.max_absence_percentage
                having count(*) filter (where a.status in (:absenceStatuses)) > 0
            )
            """;

    @Query(value = RISKY_ENROLLMENTS + """
            , page as (
                select risky.*, count(*) over () as total_count from risky
                where near_limit
                  and (cast(:status as text) is null or free = (:status = 'FREE'))
                order by absences::numeric / total desc, enrollment_id
                limit :size offset :offset
            )
            select page.enrollment_id as enrollmentId,
                   page.student_id as studentId,
                   person.name as firstName,
                   person.last_name as lastName,
                   person.dni as documentNumber,
                   program.id as programId,
                   program.name as programName,
                   subject.name as subjectName,
                   section.name as sectionName,
                   page.last_class_date as lastClassDate,
                   page.total_count as totalCount
            from page
            join student on student.id = page.student_id
            join person on person.id = student.person_id
            join program on program.id = page.program_id
            join subject_section section on section.id = page.section_id
            join subject on subject.id = section.subject_id
            order by page.absences::numeric / page.total desc, page.enrollment_id
            """, nativeQuery = true)
    List<AttendanceRiskRow> findRiskPage(@Param("absenceStatuses") Collection<String> absenceStatuses,
                                         @Param("enrollmentStatuses") Collection<String> enrollmentStatuses,
                                         @Param("nearLimitShare") BigDecimal nearLimitShare,
                                         @Param("programId") Long programId,
                                         @Param("termId") Long termId,
                                         @Param("status") String status,
                                         @Param("unrestricted") boolean unrestricted,
                                         @Param("subjectSectionIds") Collection<Long> subjectSectionIds,
                                         @Param("programCohortIds") Collection<Long> programCohortIds,
                                         @Param("size") int size,
                                         @Param("offset") long offset);

    @Query(value = RISKY_ENROLLMENTS + """
            select count(*) filter (where near_limit and not free) as nearLimit,
                   count(*) filter (where free) as free
            from risky
            where cast(:status as text) is null or free = (:status = 'FREE')
            """, nativeQuery = true)
    AttendanceRiskCounts countRisk(@Param("absenceStatuses") Collection<String> absenceStatuses,
                                   @Param("enrollmentStatuses") Collection<String> enrollmentStatuses,
                                   @Param("nearLimitShare") BigDecimal nearLimitShare,
                                   @Param("programId") Long programId,
                                   @Param("termId") Long termId,
                                   @Param("status") String status,
                                   @Param("unrestricted") boolean unrestricted,
                                   @Param("subjectSectionIds") Collection<Long> subjectSectionIds,
                                   @Param("programCohortIds") Collection<Long> programCohortIds);
}
