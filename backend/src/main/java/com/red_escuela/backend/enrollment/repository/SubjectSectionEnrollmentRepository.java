package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectSectionEnrollmentRepository extends JpaRepository<SubjectSectionEnrollment, Long> {
    @Modifying
    @Query("delete from SubjectSectionEnrollment e where e.id in :ids")
    int deleteByIdIn(@Param("ids") Collection<Long> ids);

    long countBySubjectSectionIdAndStatusIn(Long sectionId, List<EnrollmentStatus> statuses);

    boolean existsByProgramEnrollmentIdAndSubjectSectionIdInAndStatusIn(Long programEnrollmentId, Collection<Long> subjectSectionIds,
                                                                        Collection<EnrollmentStatus> statuses);

    @Query("""
            select e.subjectSection.id as targetId, count(distinct e.student.id) as total
            from SubjectSectionEnrollment e
            where e.subjectSection.id in :sectionIds and e.status in :statuses
            group by e.subjectSection.id
            """)
    List<TargetStudentCount> countStudentsBySectionIds(@Param("sectionIds") Collection<Long> sectionIds,
                                                       @Param("statuses") Collection<EnrollmentStatus> statuses);

    List<SubjectSectionEnrollment> findByProgramEnrollmentIdAndStatusAndFinalGradeType(
            Long programEnrollmentId, EnrollmentStatus status, FinalGradeType finalGradeType);

    List<SubjectSectionEnrollment> findByProgramEnrollmentId(Long programEnrollmentId);

    @Query("""
            select e.id from SubjectSectionEnrollment e
            where e.status = :status and e.finalGradeType = :finalGradeType
            and e.finalScoreDate is not null and e.finalScoreDate < :gradedBefore
            order by e.id
            """)
    List<Long> findIdsByStatusAndFinalGradeTypeGradedBefore(
            @Param("status") EnrollmentStatus status, @Param("finalGradeType") FinalGradeType finalGradeType,
            @Param("gradedBefore") LocalDate gradedBefore);

    List<SubjectSectionEnrollment> findByProgramEnrollmentIdAndStatusIn(Long programEnrollmentId, List<EnrollmentStatus> statuses);

    List<SubjectSectionEnrollment> findByProgramEnrollmentIdInAndStatusIn(java.util.Collection<Long> programEnrollmentIds, List<EnrollmentStatus> statuses);

    List<SubjectSectionEnrollment> findByStudentId(Long studentId);

    @Query("""
            select distinct e from SubjectSectionEnrollment e
            join fetch e.programEnrollment pe join fetch pe.program
            join fetch e.subjectSection ss join fetch ss.subject
            left join fetch ss.instructors i left join fetch i.instructor ins left join fetch ins.person
            where pe.id = :programEnrollmentId
            """)
    List<SubjectSectionEnrollment> findDetailedByProgramEnrollmentId(@Param("programEnrollmentId") Long programEnrollmentId);

    @Query("""
            select distinct e from SubjectSectionEnrollment e
            join fetch e.programEnrollment pe join fetch pe.program
            join fetch e.subjectSection ss join fetch ss.subject
            left join fetch ss.instructors i left join fetch i.instructor ins left join fetch ins.person
            where e.student.id = :studentId
            order by e.id
            """)
    List<SubjectSectionEnrollment> findDetailedByStudentId(@Param("studentId") Long studentId);

    @Query("""
            select e from SubjectSectionEnrollment e
            join fetch e.subjectSection ss join fetch ss.subject
            where e.id in :ids
            """)
    List<SubjectSectionEnrollment> findWithSectionByIdIn(@Param("ids") java.util.Collection<Long> ids);

    @Query("""
            select e from SubjectSectionEnrollment e
            join fetch e.subjectSection ss join fetch ss.subject
            where e.programEnrollment.id = :programEnrollmentId
            """)
    List<SubjectSectionEnrollment> findWithSectionByProgramEnrollmentId(@Param("programEnrollmentId") Long programEnrollmentId);

    @Query("""
            select e from SubjectSectionEnrollment e
            join fetch e.subjectSection ss join fetch ss.subject
            where e.student.id = :studentId and e.status in :statuses
            order by ss.id
            """)
    List<SubjectSectionEnrollment> findWithSectionByStudentIdAndStatusIn(
            @Param("studentId") Long studentId, @Param("statuses") List<EnrollmentStatus> statuses);

    List<SubjectSectionEnrollment> findBySubjectSectionIdAndStatusIn(Long subjectSectionId, List<EnrollmentStatus> statuses);

    @Query("""
            select e from SubjectSectionEnrollment e
            join fetch e.student s join fetch s.person join fetch e.subjectSection
            join fetch e.programEnrollment pe left join fetch pe.programCohort
            where e.subjectSection.id = :sectionId and e.status in :statuses
            """)
    List<SubjectSectionEnrollment> findWithStudentBySectionIdAndStatusIn(
            @Param("sectionId") Long sectionId, @Param("statuses") List<EnrollmentStatus> statuses);

    Optional<SubjectSectionEnrollment> findFirstBySubjectSectionIdAndStatusOrderByEnrolledAtAsc(
            Long subjectSectionId, EnrollmentStatus status);

    List<SubjectSectionEnrollment> findBySubjectSectionIdAndStatusOrderByEnrolledAtAsc(
            Long subjectSectionId, EnrollmentStatus status);

    interface PrerequisiteStatusRow {
        Long getProgramEnrollmentId();

        Long getSubjectId();

        EnrollmentStatus getStatus();

        com.red_escuela.backend.shared.domain.Grade getFinalScore();

        Long getTermId();

        java.time.LocalDate getFinalScoreDate();

        Long getEnrollmentId();
    }

    @Query("""
            select e.programEnrollment.id as programEnrollmentId, e.subjectSection.subject.id as subjectId, e.status as status,
            e.finalScore as finalScore, e.subjectSection.term.id as termId, e.finalScoreDate as finalScoreDate,
            e.id as enrollmentId
            from SubjectSectionEnrollment e
            where e.programEnrollment.id in :programEnrollmentIds and e.subjectSection.subject.id in :subjectIds
            and e.status in :statuses
            """)
    List<PrerequisiteStatusRow> findPrerequisiteStatusRows(
            @Param("programEnrollmentIds") java.util.Collection<Long> programEnrollmentIds,
            @Param("subjectIds") java.util.Collection<Long> subjectIds,
            @Param("statuses") java.util.Collection<EnrollmentStatus> statuses);

    interface StatusMatrixCourseworkRow {
        Long getProgramEnrollmentId();

        Long getSubjectId();

        Long getEnrollmentId();

        EnrollmentStatus getStatus();

        com.red_escuela.backend.shared.domain.Grade getFinalScore();

        java.time.LocalDate getFinalScoreDate();
    }

    @Query("""
            select e.programEnrollment.id as programEnrollmentId, e.subjectSection.subject.id as subjectId,
                   e.id as enrollmentId, e.status as status, e.finalScore as finalScore,
                   e.finalScoreDate as finalScoreDate
            from SubjectSectionEnrollment e
            where e.programEnrollment.plan.id = :planId and e.status in :statuses
            """)
    List<StatusMatrixCourseworkRow> findStatusMatrixCourseworkRows(@Param("planId") Long planId,
            @Param("statuses") java.util.Collection<EnrollmentStatus> statuses);

    interface CurriculumProgressRow {
        Long getEnrollmentId();

        Long getSubjectId();

        EnrollmentStatus getStatus();

        com.red_escuela.backend.shared.domain.Grade getFinalScore();

        java.time.LocalDate getFinalScoreDate();
    }

    @Query("""
            select e.id as enrollmentId, e.subjectSection.subject.id as subjectId, e.status as status, e.finalScore as finalScore,
            e.finalScoreDate as finalScoreDate
            from SubjectSectionEnrollment e
            where e.programEnrollment.id = :programEnrollmentId
            """)
    List<CurriculumProgressRow> findCurriculumProgressRows(@Param("programEnrollmentId") Long programEnrollmentId);

    @Query("""
            select min(e.subjectSection.term.startDate)
            from SubjectSectionEnrollment e
            where e.programEnrollment.id = :programEnrollmentId and e.status in :statuses
            """)
    Optional<LocalDateTime> findFirstTermStartOfProgramEnrollment(
            @Param("programEnrollmentId") Long programEnrollmentId,
            @Param("statuses") Collection<EnrollmentStatus> statuses);

    List<SubjectSectionEnrollment> findByProgramEnrollmentIdAndSubjectSection_Subject_IdAndStatusIn(
            Long programEnrollmentId, Long subjectId, List<EnrollmentStatus> statuses);

    Optional<SubjectSectionEnrollment> findByStudentIdAndSubjectSectionId(Long studentId, Long subjectSectionId);

    boolean existsBySubjectSectionIdAndStatusIn(Long sectionId, List<EnrollmentStatus> statuses);

    boolean existsBySubjectSectionTermIdAndStatusIn(Long termId, List<EnrollmentStatus> statuses);

    boolean existsByProgramEnrollmentIdAndStatusIn(Long programEnrollmentId, List<EnrollmentStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from SubjectSectionEnrollment e where e.id = :id")
    Optional<SubjectSectionEnrollment> findByIdForUpdate(@Param("id") Long id);

    @Query("select e.programEnrollment.id from SubjectSectionEnrollment e where e.id = :id")
    Optional<Long> findProgramEnrollmentIdById(@Param("id") Long id);

    @Query("select e.subjectSection.id from SubjectSectionEnrollment e where e.id = :id")
    Optional<Long> findSubjectSectionIdById(@Param("id") Long id);

    @Query("""
            select s.id as id, concat(sub.name, ', ', s.name) as name, t.description as termDescription, t.year as termYear,
                   s.capacity as capacity,
                   count(case when e.status in :occupying then 1 end) as occupied,
                   count(case when e.status = :waiting then 1 end) as waiting,
                   case when t.enrollmentOverride = com.red_escuela.backend.academicstructure.entity.TermEnrollmentOverride.OPEN then null else t.enrollmentEnd end as nextExpiry
            from SubjectSection s join s.subject sub join s.term t
            left join SubjectSectionEnrollment e on e.subjectSection = s
            where (:sectionId is null or s.id = :sectionId) and (:termId is null or t.id = :termId)
            group by s.id, sub.name, s.name, t.description, t.year, s.capacity, t.enrollmentEnd, t.enrollmentOverride
            having (:sectionId is not null or count(case when e.status = :waiting then 1 end) > 0)
            """)
    List<WaitlistQueueRow> findWaitlistQueueRows(@Param("sectionId") Long sectionId, @Param("termId") Long termId,
                                                 @Param("occupying") java.util.Collection<EnrollmentStatus> occupying,
                                                 @Param("waiting") EnrollmentStatus waiting);

    @Query("""
            select e.id as enrollmentId, st.id as studentId, concat(p.name, ' ', p.lastname) as fullName, p.dni as documentNumber,
                   e.enrolledAt as joinedAt, e.waitlistPrioritizedAt as prioritizedAt, e.programEnrollment.id as programEnrollmentId, s.subject.id as subjectId,
                   s.id as sectionId, s.term.id as termId
            from SubjectSectionEnrollment e join e.student st join st.person p join e.subjectSection s
            where s.id = :sectionId and e.status = :waiting
            order by e.waitlistPrioritizedAt desc nulls last, e.enrolledAt asc, e.id asc
            """)
    List<ProgramWaitlistEntryRow> findWaitlistEntryRows(@Param("sectionId") Long sectionId, @Param("waiting") EnrollmentStatus waiting);

    @Query("""
            select distinct s.id
            from SubjectSectionEnrollment e join e.student st join st.person p join e.subjectSection s
            where e.status = :waiting
              and (lower(concat(p.name, ' ', p.lastname)) like :pattern
                or lower(concat(p.lastname, ' ', p.name)) like :pattern
                or p.dni like :pattern)
            """)
    List<Long> findWaitlistQueueIdsByPerson(@Param("pattern") String pattern, @Param("waiting") EnrollmentStatus waiting);

    @Query("select e.id as enrollmentId, e.student.id as studentId from SubjectSectionEnrollment e where e.subjectSection.id = :sectionId")
    List<WaitlistEnrollmentStudentRow> findWaitlistEnrollmentStudentRows(@Param("sectionId") Long sectionId);

    @Query("select new com.red_escuela.backend.enrollment.repository.SectionEnrollmentPairRow(e.student.id, e.subjectSection.id) from SubjectSectionEnrollment e where e.student.id in :studentIds and e.subjectSection.id in :sectionIds")
    List<SectionEnrollmentPairRow> findPairRowsByStudentIdInAndSubjectSectionIdIn(@Param("studentIds") java.util.Collection<Long> studentIds, @Param("sectionIds") java.util.Collection<Long> sectionIds);

    @Query("""
            select new com.red_escuela.backend.enrollment.repository.PersonCurrentCourseRow(
                e.student.person.id, pe.program.name, e.subjectSection.subject.name, e.subjectSection.name)
            from SubjectSectionEnrollment e join e.programEnrollment pe
            where e.student.person.id in :personIds and e.status in :statuses
            order by e.student.person.id, e.enrolledAt desc nulls last, e.id desc
            """)
    List<PersonCurrentCourseRow> findCurrentCourseRowsByPersonIdIn(@Param("personIds") Collection<Long> personIds,
                                                                   @Param("statuses") Collection<EnrollmentStatus> statuses);

    @Query("select distinct e.student.person.id from SubjectSectionEnrollment e where e.subjectSection.subject.id = :subjectId and e.status in :statuses and e.student.person.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE")
    java.util.List<Long> findStudentPersonIdsBySubjectAndStatusIn(Long subjectId, java.util.Collection<EnrollmentStatus> statuses);

    @Query("select distinct e.student.person.id from SubjectSectionEnrollment e where e.status in :statuses and e.student.person.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE")
    java.util.List<Long> findStudentPersonIdsByStatusIn(java.util.Collection<EnrollmentStatus> statuses);

    @Query("select distinct e.subjectSection.id from SubjectSectionEnrollment e where e.status = :waiting and e.subjectSection.term.enrollmentEnd < :now and (e.subjectSection.term.enrollmentOverride is null or e.subjectSection.term.enrollmentOverride <> com.red_escuela.backend.academicstructure.entity.TermEnrollmentOverride.OPEN)")
    List<Long> findWaitlistedQueueIdsPastEnrollmentEnd(@Param("now") LocalDateTime now, @Param("waiting") EnrollmentStatus waiting);

    @Query("select e.id from SubjectSectionEnrollment e where e.status = :waiting and e.waitlistExpiryRemindedAt is null and e.subjectSection.term.enrollmentEnd > :now and e.subjectSection.term.enrollmentEnd <= :until and (e.subjectSection.term.enrollmentOverride is null or e.subjectSection.term.enrollmentOverride <> com.red_escuela.backend.academicstructure.entity.TermEnrollmentOverride.CLOSED) order by e.id")
    List<Long> findWaitlistedIdsToRemind(@Param("now") LocalDateTime now, @Param("until") LocalDateTime until, @Param("waiting") EnrollmentStatus waiting);

    @Query("select new com.red_escuela.backend.enrollment.repository.ActiveEnrollmentLimitRow(e.id, e.student.id, e.subjectSection.maxAbsenceRate) from SubjectSectionEnrollment e where e.student.id in :studentIds and e.status in :statuses")
    List<ActiveEnrollmentLimitRow> findActiveLimitRowsByStudentIdIn(@Param("studentIds") java.util.Collection<Long> studentIds, @Param("statuses") java.util.Collection<EnrollmentStatus> statuses);

    long countBySubjectSectionIdAndStatusInAndAttemptNumberGreaterThan(Long sectionId, Collection<EnrollmentStatus> statuses, Integer attemptNumber);

    @Query("""
            select e.id as enrollmentId, p.id as personId, p.name as name, p.lastname as lastname,
                   p.dni as dni, pr.name as titleName
            from SubjectSectionEnrollment e join e.student s join s.person p
            join e.programEnrollment pe join pe.program pr
            where e.subjectSection.subject.id = :subjectId and e.status = :status and pe.status in :programStatuses
              and (lower(p.lastname) like :pattern or lower(p.name) like :pattern
                   or lower(concat(p.lastname, ' ', p.name)) like :pattern
                   or lower(concat(p.name, ' ', p.lastname)) like :pattern
                   or p.dni like :pattern)
            order by p.lastname, p.name, e.id
            """)
    List<FinalExamCandidateRow> findFinalExamCandidates(@Param("subjectId") Long subjectId,
                                                        @Param("status") EnrollmentStatus status,
                                                        @Param("programStatuses") Collection<ProgramEnrollmentStatus> programStatuses,
                                                        @Param("pattern") String pattern);

    @Query("""
            select e.subjectSection.id from SubjectSectionEnrollment e
            where e.programEnrollment.program.id = :programId and e.status = :waiting
            order by e.subjectSection.id
            """)
    List<Long> findWaitingSectionIdsByProgram(@Param("programId") Long programId, @Param("waiting") EnrollmentStatus waiting);
}
