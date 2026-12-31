package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CourseSubjectSectionEnrollmentRepository extends JpaRepository<CourseSubjectSectionEnrollment, Long> {
    boolean existsByCourseSubjectSectionIdAndStatusIn(Long sectionId, List<EnrollmentStatus> statuses);

    boolean existsByCourseSubjectSectionTermIdAndStatusIn(Long termId, List<EnrollmentStatus> statuses);

    long countByCourseSubjectSectionIdAndStatusIn(Long sectionId, List<EnrollmentStatus> statuses);

    boolean existsByCourseEnrollmentIdAndCourseSubjectSectionIdInAndStatusIn(Long courseEnrollmentId, Collection<Long> courseSectionIds,
                                                                             Collection<EnrollmentStatus> statuses);

    @Query("""
            select e.courseSubjectSection.id as targetId, count(distinct e.student.id) as total
            from CourseSubjectSectionEnrollment e
            where e.courseSubjectSection.id in :sectionIds and e.status in :statuses
            group by e.courseSubjectSection.id
            """)
    List<TargetStudentCount> countStudentsBySectionIds(@Param("sectionIds") Collection<Long> sectionIds,
                                                       @Param("statuses") Collection<EnrollmentStatus> statuses);


    List<CourseSubjectSectionEnrollment> findByCourseEnrollmentId(Long courseEnrollmentId);

    List<CourseSubjectSectionEnrollment> findByCourseEnrollmentIdAndStatusIn(Long courseEnrollmentId, List<EnrollmentStatus> statuses);

    List<CourseSubjectSectionEnrollment> findByCourseEnrollmentIdInAndStatusIn(Collection<Long> courseEnrollmentIds, List<EnrollmentStatus> statuses);

    @Query("""
            select e from CourseSubjectSectionEnrollment e
            join fetch e.courseSubjectSection
            where e.id in :ids
            """)
    List<CourseSubjectSectionEnrollment> findWithSectionByIdIn(@Param("ids") Collection<Long> ids);

    List<CourseSubjectSectionEnrollment> findByStudentIdOrderByIdAsc(Long studentId);

    List<CourseSubjectSectionEnrollment> findByStudentIdAndStatusInOrderByIdAsc(Long studentId, List<EnrollmentStatus> statuses);

    List<CourseSubjectSectionEnrollment> findByStudentIdAndCourseEnrollmentIdOrderByIdAsc(Long studentId, Long courseEnrollmentId);

    @Query("""
            select e from CourseSubjectSectionEnrollment e
            join fetch e.courseSubjectSection cs join fetch cs.courseSubject
            where e.student.id = :studentId and e.status in :statuses
            order by cs.id
            """)
    List<CourseSubjectSectionEnrollment> findWithSectionByStudentIdAndStatusIn(
            @Param("studentId") Long studentId, @Param("statuses") List<EnrollmentStatus> statuses);

    List<CourseSubjectSectionEnrollment> findByCourseSubjectSectionIdAndStatusIn(
            Long courseSubjectSectionId, List<EnrollmentStatus> statuses);

    @Query("""
            select e from CourseSubjectSectionEnrollment e
            join fetch e.student s join fetch s.person join fetch e.courseSubjectSection
            where e.courseSubjectSection.id = :sectionId and e.status in :statuses
            """)
    List<CourseSubjectSectionEnrollment> findWithStudentBySectionIdAndStatusIn(
            @Param("sectionId") Long sectionId, @Param("statuses") List<EnrollmentStatus> statuses);

    Optional<CourseSubjectSectionEnrollment> findFirstByCourseSubjectSectionIdAndStatusOrderByEnrolledAtAsc(
            Long courseSubjectSectionId, EnrollmentStatus status);

    Optional<CourseSubjectSectionEnrollment> findByStudentIdAndCourseSubjectSectionId(Long studentId, Long courseSubjectSectionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CourseSubjectSectionEnrollment e where e.id = :id")
    Optional<CourseSubjectSectionEnrollment> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select s.id as id, concat(cs.name, ', ', s.name) as name, t.description as termDescription, t.year as termYear,
                   s.capacity as capacity,
                   count(case when e.status in :occupying then 1 end) as occupied,
                   count(case when e.status = :waiting then 1 end) as waiting,
                   coalesce(cy.coursePeriod.registrationEnd, case when t.enrollmentOverride = com.red_escuela.backend.academicstructure.entity.TermEnrollmentOverride.OPEN then null else t.enrollmentEnd end) as nextExpiry
            from CourseSubjectSection s join s.courseSubject cs join s.term t left join s.academicOfferingCycle cy
            left join CourseSubjectSectionEnrollment e on e.courseSubjectSection = s
            where (:sectionId is null or s.id = :sectionId) and (:termId is null or t.id = :termId)
            group by s.id, cs.name, s.name, t.description, t.year, s.capacity, t.enrollmentEnd, t.enrollmentOverride, cy.coursePeriod.registrationEnd
            having (:sectionId is not null or count(case when e.status = :waiting then 1 end) > 0)
            """)
    List<WaitlistQueueRow> findWaitlistQueueRows(@Param("sectionId") Long sectionId, @Param("termId") Long termId,
                                                 @Param("occupying") java.util.Collection<EnrollmentStatus> occupying,
                                                 @Param("waiting") EnrollmentStatus waiting);

    @Query("""
            select e.id as enrollmentId, st.id as studentId, concat(p.name, ' ', p.lastname) as fullName, p.dni as documentNumber,
                   e.enrolledAt as joinedAt, e.waitlistPrioritizedAt as prioritizedAt
            from CourseSubjectSectionEnrollment e join e.student st join st.person p
            where e.courseSubjectSection.id = :sectionId and e.status = :waiting
            order by e.waitlistPrioritizedAt desc nulls last, e.enrolledAt asc, e.id asc
            """)
    List<WaitlistEntryRow> findWaitlistEntryRows(@Param("sectionId") Long sectionId, @Param("waiting") EnrollmentStatus waiting);

    @Query("""
            select distinct e.courseSubjectSection.id
            from CourseSubjectSectionEnrollment e join e.student st join st.person p
            where e.status = :waiting
              and (lower(concat(p.name, ' ', p.lastname)) like :pattern
                or lower(concat(p.lastname, ' ', p.name)) like :pattern
                or p.dni like :pattern)
            """)
    List<Long> findWaitlistQueueIdsByPerson(@Param("pattern") String pattern, @Param("waiting") EnrollmentStatus waiting);

    @Query("select e.id as enrollmentId, e.student.id as studentId from CourseSubjectSectionEnrollment e where e.courseSubjectSection.id = :sectionId")
    List<WaitlistEnrollmentStudentRow> findWaitlistEnrollmentStudentRows(@Param("sectionId") Long sectionId);

    @Query("select distinct s.id from CourseSubjectSectionEnrollment e join e.courseSubjectSection s join s.term t left join s.academicOfferingCycle cy where e.status = :waiting and (cy.coursePeriod.registrationEnd < :now or (cy.coursePeriod.registrationEnd is null and t.enrollmentEnd < :now and (t.enrollmentOverride is null or t.enrollmentOverride <> com.red_escuela.backend.academicstructure.entity.TermEnrollmentOverride.OPEN)))")
    List<Long> findWaitlistedQueueIdsPastEnrollmentEnd(@Param("now") LocalDateTime now, @Param("waiting") EnrollmentStatus waiting);

    @Query("select e.id from CourseSubjectSectionEnrollment e join e.courseSubjectSection s join s.term t left join s.academicOfferingCycle cy where e.status = :waiting and e.waitlistExpiryRemindedAt is null and ((cy.coursePeriod.registrationEnd > :now and cy.coursePeriod.registrationEnd <= :until) or (cy.coursePeriod.registrationEnd is null and t.enrollmentEnd > :now and t.enrollmentEnd <= :until and (t.enrollmentOverride is null or t.enrollmentOverride <> com.red_escuela.backend.academicstructure.entity.TermEnrollmentOverride.CLOSED))) order by e.id")
    List<Long> findWaitlistedIdsToRemind(@Param("now") LocalDateTime now, @Param("until") LocalDateTime until, @Param("waiting") EnrollmentStatus waiting);

    @Query("select new com.red_escuela.backend.enrollment.repository.ActiveEnrollmentLimitRow(e.id, e.student.id, e.courseSubjectSection.maxAbsenceRate) from CourseSubjectSectionEnrollment e where e.student.id in :studentIds and e.status in :statuses")
    List<ActiveEnrollmentLimitRow> findActiveLimitRowsByStudentIdIn(@Param("studentIds") java.util.Collection<Long> studentIds, @Param("statuses") java.util.Collection<EnrollmentStatus> statuses);

    long countByCourseSubjectSectionIdAndStatusInAndAttemptNumberGreaterThan(Long sectionId, Collection<EnrollmentStatus> statuses, Integer attemptNumber);

    @Query("""
            select e.id as enrollmentId, p.id as personId, p.name as name, p.lastname as lastname,
                   p.dni as dni, ce.course.name as titleName
            from CourseSubjectSectionEnrollment e join e.student s join s.person p join e.courseEnrollment ce
            where e.courseSubjectSection.courseSubject.id = :courseSubjectId and e.status = :status
              and (lower(p.lastname) like :pattern or lower(p.name) like :pattern
                   or lower(concat(p.lastname, ' ', p.name)) like :pattern
                   or lower(concat(p.name, ' ', p.lastname)) like :pattern
                   or p.dni like :pattern)
            order by p.lastname, p.name, e.id
            """)
    List<FinalExamCandidateRow> findFinalExamCandidates(@Param("courseSubjectId") Long courseSubjectId,
                                                        @Param("status") EnrollmentStatus status,
                                                        @Param("pattern") String pattern);
}
