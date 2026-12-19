package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface StudentAcademicSignalsRepository extends JpaRepository<ProgramEnrollment, Long> {

    @Query(value = """
            with period as (
                select coalesce(cast(:termId as bigint),
                                (select t.id from term t where t.start_date <= :now order by t.start_date desc limit 1)) as term_id
            ),
            section_enrollments as (
                select e.id as section_enrollment_id,
                       pe.student_id,
                       pe.program_id,
                       e.status,
                       exists (
                           select 1 from attendance a
                           where a.program_section_enrollment_id = e.id and a.class_date between :windowStart and :today
                       ) as had_class,
                       exists (
                           select 1 from attendance a
                           where a.program_section_enrollment_id = e.id and a.class_date between :windowStart and :today
                             and a.status in ('PRESENT', 'LATE', 'JUSTIFIED')
                       ) or exists (
                           select 1 from grade_item gi
                           where gi.program_section_enrollment_id = e.id and gi.date >= :windowStartAt
                       ) as had_activity
                from subject_section_enrollment e
                join subject_section ss on ss.id = e.program_section_id
                join program_enrollment pe on pe.id = e.program_enrollment_id
                join period on ss.term_id = period.term_id
                where e.status in (:periodStatuses)
                  and (cast(:programId as bigint) is null or pe.program_id = :programId)
            ),
            per_student as (
                select student_id,
                       program_id,
                       count(*) filter (where status = 'FAILED') as failed_subjects,
                       coalesce(bool_or(status in (:attendingStatuses) and had_class), false)
                           and not coalesce(bool_or(status in (:attendingStatuses) and had_activity), false) as no_activity
                from section_enrollments
                group by student_id, program_id
            )
            select per_student.student_id as studentId,
                   person.name as firstName,
                   person.last_name as lastName,
                   person.dni as documentNumber,
                   program.id as programId,
                   program.name as programName,
                   per_student.failed_subjects as failedSubjects,
                   per_student.no_activity as noActivity,
                   person.legacy_file is not null as imported
            from per_student
            join student on student.id = per_student.student_id
            join person on person.id = student.person_id
            join program on program.id = per_student.program_id
            order by person.last_name, person.name, per_student.student_id, program.id
            """, nativeQuery = true)
    List<StudentAcademicSignalsRow> findStudentAcademicSignals(@Param("termId") Long termId,
                                                               @Param("programId") Long programId,
                                                               @Param("now") LocalDateTime now,
                                                               @Param("today") LocalDate today,
                                                               @Param("windowStart") LocalDate windowStart,
                                                               @Param("windowStartAt") LocalDateTime windowStartAt,
                                                               @Param("periodStatuses") Collection<String> periodStatuses,
                                                               @Param("attendingStatuses") Collection<String> attendingStatuses);

    @Query(value = "select t.id from term t where t.start_date <= :now order by t.start_date desc limit 1", nativeQuery = true)
    Long findLatestStartedTermId(@Param("now") LocalDateTime now);
}
