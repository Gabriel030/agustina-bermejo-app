package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmission;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

@org.springframework.stereotype.Repository
public interface GradePublicationInboxRepository extends Repository<SectionGradeItemSubmission, Long> {

    String SECTIONS = """
            with sections as (
                select 'PROGRAM' as section_kind, s.id as section_id, sub.name as subject_name, s.name as section_name, s.code as section_code,
                       t.id as term_id, t.description as term_label
                from subject_section s
                join subject sub on sub.id = s.subject_id
                left join academic_offering_cycle cy on cy.id = s.academic_offering_cycle_id
                join term t on t.id = coalesce(cy.term_id, s.term_id)
                union all
                select 'COURSE', s.id, cs.name, s.name, s.code, t.id, t.description
                from course_section s
                join course_subject cs on cs.id = s.course_subject_id
                left join academic_offering_cycle cy on cy.id = s.academic_offering_cycle_id
                join term t on t.id = coalesce(cy.term_id, s.term_id)
            )
            """;

    @Query(value = SECTIONS + """
            select sub.section_kind as sectionKind, sub.section_id as sectionId, sec.subject_name as subjectName,
                   sec.section_name as sectionName, sec.section_code as code, sec.term_id as termId, sec.term_label as termLabel,
                   sub.grade_item_type as gradeType, sub.sequence_number as sequenceNumber,
                   (select count(*)
                    from grade_item g
                    left join subject_section_enrollment pe on pe.id = g.program_section_enrollment_id
                    left join course_section_enrollment ce on ce.id = g.course_section_enrollment_id
                    where g.type = sub.grade_item_type and g.sequence_number = sub.sequence_number
                      and (case sub.section_kind when 'PROGRAM' then pe.program_section_id else ce.course_section_id end) = sub.section_id
                   ) as gradeCount,
                   sub.submitted_by_id as submittedById, per.name || ' ' || per.last_name as submittedByName,
                   sub.submitted_at as submittedAt
            from section_grade_item_submission sub
            join sections sec on sec.section_kind = sub.section_kind and sec.section_id = sub.section_id
            join person per on per.id = sub.submitted_by_id
            where sub.status = 'PENDING_AUTHORIZATION'
              and (cast(:termId as bigint) is null or sec.term_id = :termId)
              and (cast(:sectionKind as text) is null or sub.section_kind = :sectionKind)
              and (cast(:submittedById as bigint) is null or sub.submitted_by_id = :submittedById)
              and (cast(:pattern as text) is null
                   or unaccent(lower(sec.subject_name)) like unaccent(:pattern) escape '\\'
                   or unaccent(lower(sec.section_name)) like unaccent(:pattern) escape '\\'
                   or unaccent(lower(sec.section_code)) like unaccent(:pattern) escape '\\')
            order by sub.submitted_at, sub.id
            """, nativeQuery = true)
    List<GradePublicationInboxRowView> findPending(@Param("termId") Long termId, @Param("sectionKind") String sectionKind,
            @Param("submittedById") Long submittedById, @Param("pattern") String pattern);

    @Query(value = "select count(*) from section_grade_item_submission where status = 'PENDING_AUTHORIZATION'", nativeQuery = true)
    long countPending();

    @Query(value = """
            select (select count(*) from subject where grade_publication_circuit = 'SECRETARIAT_AUTHORIZATION')
                 + (select count(*) from course_subject where grade_publication_circuit = 'SECRETARIAT_AUTHORIZATION')
            """, nativeQuery = true)
    long countSubjectsRequiringAuthorization();

    @Query(value = """
            select per.name || ' ' || per.last_name as studentName, per.dni as dni, cast(g.score as text) as score
            from grade_item g
            left join subject_section_enrollment pe on pe.id = g.program_section_enrollment_id
            left join course_section_enrollment ce on ce.id = g.course_section_enrollment_id
            join student st on st.id = coalesce(pe.student_id, ce.student_id)
            join person per on per.id = st.person_id
            where g.type = :gradeType and g.sequence_number = :sequenceNumber
              and (case :sectionKind when 'PROGRAM' then pe.program_section_id else ce.course_section_id end) = :sectionId
            order by per.last_name, per.name, g.id
            """, nativeQuery = true)
    List<GradePublicationDetailRowView> findDetail(@Param("sectionKind") String sectionKind, @Param("sectionId") Long sectionId,
            @Param("gradeType") String gradeType, @Param("sequenceNumber") int sequenceNumber);

    @Query(value = """
            select a.action as action, a.actor_person_id as actorPersonId, per.name || ' ' || per.last_name as actorName,
                   a.occurred_at as occurredAt, a.reason as reason
            from section_grade_item_submission_audit a
            join person per on per.id = a.actor_person_id
            where a.section_kind = :sectionKind and a.section_id = :sectionId
              and a.grade_item_type = :gradeType and a.sequence_number = :sequenceNumber
            order by a.occurred_at, a.id
            """, nativeQuery = true)
    List<GradePublicationHistoryRowView> findHistory(@Param("sectionKind") String sectionKind, @Param("sectionId") Long sectionId,
            @Param("gradeType") String gradeType, @Param("sequenceNumber") int sequenceNumber);
}
