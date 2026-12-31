package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@org.springframework.stereotype.Repository
public interface TeachingSectionProgressRepository extends Repository<CommissionClosure, Long> {

    @Query(value = """
            with sections as (
                select distinct 'PROGRAM' as section_kind, s.id as section_id, t.start_date as term_start, t.end_date as term_end,
                       c.status as closure_status, c.id as closure_id,
                       (select count(*) from subject_section_enrollment e
                        where e.program_section_id = s.id and e.status in (:countedStatuses)) as student_count
                from subject_section_instructor l
                join subject_section s on s.id = l.program_section_id
                left join academic_offering_cycle cy on cy.id = s.academic_offering_cycle_id
                join term t on t.id = coalesce(cy.term_id, s.term_id)
                left join commission_closure c on c.section_kind = 'PROGRAM' and c.section_id = s.id
                where l.instructor_id = :instructorId and (cy.status is null or cy.status in ('APPROVED', 'CLOSED'))
                union all
                select distinct 'COURSE' as section_kind, s.id as section_id, coalesce(cast(cy.start_date as timestamp), t.start_date) as term_start,
                       coalesce(cast(cy.end_date as timestamp), t.end_date) as term_end,
                       c.status as closure_status, c.id as closure_id,
                       (select count(*) from course_section_enrollment e
                        where e.course_section_id = s.id and e.status in (:countedStatuses)) as student_count
                from course_section_instructor l
                join course_section s on s.id = l.course_section_id
                left join academic_offering_cycle cy on cy.id = s.academic_offering_cycle_id
                join term t on t.id = coalesce(cy.term_id, s.term_id)
                left join commission_closure c on c.section_kind = 'COURSE' and c.section_id = s.id
                where l.instructor_id = :instructorId and (cy.status is null or cy.status in ('APPROVED', 'CLOSED'))
            )
            select p.section_kind as sectionKind, p.section_id as sectionId, p.term_start as termStart, p.term_end as termEnd,
                   p.closure_status as closureStatus, p.student_count as studentCount,
                   (select count(*) from commission_closure_student s where s.closure_id = p.closure_id) as snapshotCount,
                   (select count(*) from commission_closure_student s
                    where s.closure_id = p.closure_id and s.final_condition = 'PROMOTES') as approvedCount,
                   (select count(*) from commission_closure_student s
                    where s.closure_id = p.closure_id and s.final_condition = 'GOES_TO_FINAL') as toFinalCount,
                   (select count(*) from commission_closure_student s
                    where s.closure_id = p.closure_id and s.final_condition = 'FREE') as freeCount
            from sections p
            order by p.section_kind, p.section_id
            """, nativeQuery = true)
    List<TeachingSectionProgressRow> findProgressRows(@Param("instructorId") Long instructorId,
            @Param("countedStatuses") Collection<String> countedStatuses);

    @Query(value = """
            select e.program_section_id as sectionId, g.type as gradeType, g.sequence_number as sequenceNumber,
                   count(*) as total
            from grade_item g
            join subject_section_enrollment e on e.id = g.program_section_enrollment_id
            where e.program_section_id in (:sectionIds) and e.status in (:countedStatuses)
              and g.score is not null and g.type <> 'FINAL'
              and not exists (select 1 from section_grade_item_publication p
                              where p.section_kind = 'PROGRAM' and p.section_id = e.program_section_id
                                and p.grade_item_type = g.type and p.sequence_number = coalesce(g.sequence_number, -1))
            group by e.program_section_id, g.type, g.sequence_number
            """, nativeQuery = true)
    List<TeachingSectionUnpublishedGradesRow> findUnpublishedProgramGrades(@Param("sectionIds") Collection<Long> sectionIds,
            @Param("countedStatuses") Collection<String> countedStatuses);

    @Query(value = """
            select e.course_section_id as sectionId, g.type as gradeType, g.sequence_number as sequenceNumber,
                   count(*) as total
            from grade_item g
            join course_section_enrollment e on e.id = g.course_section_enrollment_id
            where e.course_section_id in (:sectionIds) and e.status in (:countedStatuses)
              and g.score is not null and g.type <> 'FINAL'
              and not exists (select 1 from section_grade_item_publication p
                              where p.section_kind = 'COURSE' and p.section_id = e.course_section_id
                                and p.grade_item_type = g.type and p.sequence_number = coalesce(g.sequence_number, -1))
            group by e.course_section_id, g.type, g.sequence_number
            """, nativeQuery = true)
    List<TeachingSectionUnpublishedGradesRow> findUnpublishedCourseGrades(@Param("sectionIds") Collection<Long> sectionIds,
            @Param("countedStatuses") Collection<String> countedStatuses);

    @Query(value = """
            select cs.program_section_id as sectionId, cs.class_date as classDate
            from class_session cs
            where cs.program_section_id in (:sectionIds) and cs.class_date between :from and :to
              and cs.status in ('HELD', 'CANCELED')
            """, nativeQuery = true)
    List<TeachingSectionHeldSessionRow> findProgramSessions(@Param("sectionIds") Collection<Long> sectionIds,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query(value = """
            select cs.course_section_id as sectionId, cs.class_date as classDate
            from class_session cs
            where cs.course_section_id in (:sectionIds) and cs.class_date between :from and :to
              and cs.status in ('HELD', 'CANCELED')
            """, nativeQuery = true)
    List<TeachingSectionHeldSessionRow> findCourseSessions(@Param("sectionIds") Collection<Long> sectionIds,
            @Param("from") LocalDate from, @Param("to") LocalDate to);
}
