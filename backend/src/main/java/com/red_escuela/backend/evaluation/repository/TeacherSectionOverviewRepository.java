package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@org.springframework.stereotype.Repository
public interface TeacherSectionOverviewRepository extends Repository<CommissionClosure, Long> {

    String PROGRAM_BRANCH = """
                        select 'PROGRAM' as section_kind, s.id as section_id, sub.name as subject_name, s.name as section_name,
                               s.code as code, coalesce(pr.name, (select p2.name from program_subject ps join program p2 on p2.id = ps.program_id where ps.subject_id = s.subject_id order by ps.id limit 1)) as career_name, t.description as term_label, t.start_date as term_start,
                               t.end_date as term_end, l.role as role, l.end_at as link_end, s.status as section_status,
                               cy.status as cycle_status,
                               (select count(*) from subject_section_enrollment e
                                where e.program_section_id = s.id and e.status in (:countedStatuses)) as student_count,
                               (select count(*) from subject_section_enrollment e
                                where e.program_section_id = s.id and e.status in (:countedStatuses)
                                  and e.attempt_number > 1) as repeating_count,
                               cfg.status as config_status, cfg.submitted_at as config_submitted_at, cfg.reviewed_at as config_reviewed_at,
                               cfg.tp1_due_date as tp1_date, cfg.tp2_due_date as tp2_date, cfg.tp3_due_date as tp3_date,
                               cfg.exam1_date as exam1_date, cfg.exam2_date as exam2_date, cfg.exam3_date as exam3_date,
                               cfg.exam4_date as exam4_date, cfg.final_call1_date as final1_date, cfg.final_call2_date as final2_date,
                               c.status as closure_status, c.id as closure_id
                        from subject_section_instructor l
                        join subject_section s on s.id = l.program_section_id
                        join subject sub on sub.id = s.subject_id
                        left join academic_offering_cycle cy on cy.id = s.academic_offering_cycle_id
                        left join program pr on pr.id = cy.program_id
                        join term t on t.id = coalesce(cy.term_id, s.term_id)
                        left join section_evaluation_config cfg on cfg.subject_section_id = s.id
                        left join commission_closure c on c.section_kind = 'PROGRAM' and c.section_id = s.id
                        where l.instructor_id = :instructorId

            """;

    String COURSE_BRANCH = """
                        select 'COURSE' as section_kind, s.id as section_id, cs.name as subject_name, s.name as section_name,
                               s.code as code, co.name as career_name, t.description as term_label, t.start_date as term_start,
                               t.end_date as term_end, l.role as role, l.end_at as link_end, s.status as section_status,
                               cy.status as cycle_status,
                               (select count(*) from course_section_enrollment e
                                where e.course_section_id = s.id and e.status in (:countedStatuses)) as student_count,
                               (select count(*) from course_section_enrollment e
                                where e.course_section_id = s.id and e.status in (:countedStatuses)
                                  and e.attempt_number > 1) as repeating_count,
                               cfg.status as config_status, cfg.submitted_at as config_submitted_at, cfg.reviewed_at as config_reviewed_at,
                               cfg.tp1_due_date as tp1_date, cfg.tp2_due_date as tp2_date, cfg.tp3_due_date as tp3_date,
                               cfg.exam1_date as exam1_date, cfg.exam2_date as exam2_date, cfg.exam3_date as exam3_date,
                               cfg.exam4_date as exam4_date, cfg.final_call1_date as final1_date, cfg.final_call2_date as final2_date,
                               c.status as closure_status, c.id as closure_id
                        from course_section_instructor l
                        join course_section s on s.id = l.course_section_id
                        join course_subject cs on cs.id = s.course_subject_id
                        left join academic_offering_cycle cy on cy.id = s.academic_offering_cycle_id
                        left join course co on co.id = coalesce(cy.course_id, cs.course_id)
                        join term t on t.id = coalesce(cy.term_id, s.term_id)
                        left join section_evaluation_config cfg on cfg.course_section_id = s.id
                        left join commission_closure c on c.section_kind = 'COURSE' and c.section_id = s.id
                        where l.instructor_id = :instructorId

            """;

    String SECTIONS = "with sections as (" + PROGRAM_BRANCH + " union all " + COURSE_BRANCH + "), "
            + "scoped as (select * from sections sec where (sec.cycle_status is null or sec.cycle_status in ('APPROVED', 'CLOSED')) "
            + "and ((:phase = 'CURRENT' and (sec.link_end is null or sec.link_end > :now) and sec.section_status = 'ACTIVE' "
            + "and (sec.term_end is null or sec.term_end > :now) and coalesce(sec.closure_status, 'DRAFT_AVAILABLE') <> 'CLOSED') "
            + "or (:phase = 'HISTORY' and ((sec.term_end is not null and sec.term_end <= :now) or sec.closure_status = 'CLOSED')))) ";

    @Query(value = SECTIONS + """
            select count(distinct (p.section_kind || ':' || p.section_id)) from scoped p
            """, nativeQuery = true)
    long countSections(@Param("instructorId") Long instructorId, @Param("now") LocalDateTime now,
            @Param("phase") String phase, @Param("countedStatuses") Collection<String> countedStatuses);

    @Query(value = SECTIONS + """
            select p.section_kind as sectionKind, p.section_id as sectionId, p.subject_name as subjectName,
                   p.section_name as sectionName, p.code as code, p.career_name as careerName, p.term_label as termLabel,
                   p.term_start as termStart, p.term_end as termEnd, p.role as role, p.link_end as linkEnd,
                   p.student_count as studentCount, p.repeating_count as repeatingCount, p.config_status as configStatus,
                   p.config_submitted_at as configSubmittedAt, p.config_reviewed_at as configReviewedAt,
                   p.tp1_date as tp1Date, p.tp2_date as tp2Date, p.tp3_date as tp3Date,
                   p.exam1_date as exam1Date, p.exam2_date as exam2Date, p.exam3_date as exam3Date, p.exam4_date as exam4Date,
                   p.final1_date as final1Date, p.final2_date as final2Date, p.closure_status as closureStatus,
                   (select count(*) from commission_closure_student s where s.closure_id = p.closure_id) as snapshotCount,
                   (select count(*) from commission_closure_student s
                    where s.closure_id = p.closure_id and s.final_condition = 'PROMOTES') as approvedCount,
                   (select count(*) from commission_closure_student s
                    where s.closure_id = p.closure_id and s.final_condition = 'GOES_TO_FINAL') as toFinalCount,
                   (select count(*) from commission_closure_student s
                    where s.closure_id = p.closure_id and s.final_condition = 'FREE') as freeCount
            from scoped p
            order by p.section_kind, p.section_id
            """, nativeQuery = true)
    List<TeacherSectionLinkRow> findLinks(@Param("instructorId") Long instructorId, @Param("now") LocalDateTime now,
            @Param("phase") String phase, @Param("countedStatuses") Collection<String> countedStatuses);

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
    List<TeacherUnpublishedGradesRow> findUnpublishedProgramGrades(@Param("sectionIds") Collection<Long> sectionIds,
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
    List<TeacherUnpublishedGradesRow> findUnpublishedCourseGrades(@Param("sectionIds") Collection<Long> sectionIds,
            @Param("countedStatuses") Collection<String> countedStatuses);

    @Query(value = """
            select cs.program_section_id as sectionId, cs.class_date as classDate
            from class_session cs
            where cs.program_section_id in (:sectionIds) and cs.class_date between :from and :to
              and cs.status in ('HELD', 'CANCELED')
            """, nativeQuery = true)
    List<TeacherHeldSessionRow> findProgramSessions(@Param("sectionIds") Collection<Long> sectionIds,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query(value = """
            select cs.course_section_id as sectionId, cs.class_date as classDate
            from class_session cs
            where cs.course_section_id in (:sectionIds) and cs.class_date between :from and :to
              and cs.status in ('HELD', 'CANCELED')
            """, nativeQuery = true)
    List<TeacherHeldSessionRow> findCourseSessions(@Param("sectionIds") Collection<Long> sectionIds,
            @Param("from") LocalDate from, @Param("to") LocalDate to);
}
