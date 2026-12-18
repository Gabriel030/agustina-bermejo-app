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
            , named as (
                select risky.*,
                       person.name as first_name,
                       person.last_name as last_name,
                       person.dni as document_number,
                       program.name as program_name,
                       subject.name as subject_name,
                       section.name as section_name
                from risky
                join student on student.id = risky.student_id
                join person on person.id = student.person_id
                join program on program.id = risky.program_id
                join subject_section section on section.id = risky.section_id
                join subject on subject.id = section.subject_id
                where near_limit
                  and (cast(:status as text) is null or free = (:status = 'FREE'))
            ),
            filtered as (
                select named.*, count(*) over () as total_count
                from named
                where cast(:pattern as text) is null
                   or unaccent(lower(named.last_name || ' ' || named.first_name)) like unaccent(:pattern) escape '\\'
                   or unaccent(lower(named.first_name || ' ' || named.last_name)) like unaccent(:pattern) escape '\\'
                   or lower(named.document_number) like :pattern escape '\\'
                   or unaccent(lower(named.subject_name)) like unaccent(:pattern) escape '\\'
                   or unaccent(lower(named.section_name)) like unaccent(:pattern) escape '\\'
                   or unaccent(lower(named.program_name)) like unaccent(:pattern) escape '\\'
            ),
            keyed as (
                select filtered.*,
                       case cast(:sort as text)
                           when 'STUDENT' then lower(filtered.last_name || ' ' || filtered.first_name)
                           when 'SUBJECT' then lower(filtered.subject_name || ' ' || filtered.section_name)
                           when 'PROGRAM' then lower(filtered.program_name)
                       end as sort_text,
                       case cast(:sort as text)
                           when 'ABSENCES' then filtered.absences::numeric / filtered.total
                           when 'STATUS' then case when filtered.free then 1 else 0 end
                       end as sort_number,
                       case cast(:sort as text) when 'LAST_CLASS' then filtered.last_class_date end as sort_date
                from filtered
            ),
            page as (
                select keyed.*
                from keyed
                order by case when cast(:sort as text) is null then keyed.absences::numeric / keyed.total end desc,
                         case when not cast(:descending as boolean) then keyed.sort_text end asc,
                         case when cast(:descending as boolean) then keyed.sort_text end desc,
                         case when not cast(:descending as boolean) then keyed.sort_number end asc,
                         case when cast(:descending as boolean) then keyed.sort_number end desc,
                         case when not cast(:descending as boolean) then keyed.sort_date end asc,
                         case when cast(:descending as boolean) then keyed.sort_date end desc,
                         keyed.enrollment_id
                limit :size offset :offset
            )
            select page.enrollment_id as enrollmentId,
                   page.student_id as studentId,
                   page.first_name as firstName,
                   page.last_name as lastName,
                   page.document_number as documentNumber,
                   page.program_id as programId,
                   page.program_name as programName,
                   page.subject_name as subjectName,
                   page.section_name as sectionName,
                   page.last_class_date as lastClassDate,
                   page.total_count as totalCount
            from page
            order by case when cast(:sort as text) is null then page.absences::numeric / page.total end desc,
                     case when not cast(:descending as boolean) then page.sort_text end asc,
                     case when cast(:descending as boolean) then page.sort_text end desc,
                     case when not cast(:descending as boolean) then page.sort_number end asc,
                     case when cast(:descending as boolean) then page.sort_number end desc,
                     case when not cast(:descending as boolean) then page.sort_date end asc,
                     case when cast(:descending as boolean) then page.sort_date end desc,
                     page.enrollment_id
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
                                         @Param("pattern") String pattern,
                                         @Param("sort") String sort,
                                         @Param("descending") boolean descending,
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
