package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {
    boolean existsByStudentIdAndStatusIn(Long studentId, Collection<EnrollmentStatus> statuses);

    interface GraduationCandidateRow {
        Long getEnrollmentId();

        Long getStudentId();

        String getLastname();

        String getName();

        DocumentType getDocumentType();

        String getDocumentNumber();

        String getTitleName();
    }

    @Query("""
            select e.id as enrollmentId, e.student.id as studentId, p.lastname as lastname, p.name as name,
                   p.documentType as documentType, p.dni as documentNumber, e.course.name as titleName
            from CourseEnrollment e join e.student s join s.person p
            where e.status not in :rejected
              and (:pattern is null or lower(p.lastname) like :pattern or lower(p.name) like :pattern
                   or lower(concat(p.lastname, ' ', p.name)) like :pattern or lower(concat(p.name, ' ', p.lastname)) like :pattern
                   or p.dni like :pattern)
            order by p.lastname, p.name, e.id
            """)
    List<GraduationCandidateRow> findGraduationCandidates(@Param("rejected") Collection<EnrollmentStatus> rejected,
                                                          @Param("pattern") String pattern);

    List<CourseEnrollment> findByStudentId(Long studentId);

    @EntityGraph(attributePaths = {"student", "student.person", "course"})
    @Query("select e from CourseEnrollment e where e.id in :ids")
    List<CourseEnrollment> findAllWithStudentAndCourseByIdIn(@Param("ids") Collection<Long> ids);

    List<CourseEnrollment> findByStudentIdAndCourseIdAndStatusIn(
            Long studentId, Long courseId, List<EnrollmentStatus> statuses);

    List<CourseEnrollment> findByStatus(EnrollmentStatus status);

    List<CourseEnrollment> findByCourseIdAndStatusIn(Long courseId, List<EnrollmentStatus> statuses);

    @Query("select e.id from CourseEnrollment e where e.academicOfferingCycleId = :editionId")
    List<Long> findIdsByEditionId(@Param("editionId") Long editionId);

    long countByAcademicOfferingCycleIdAndStatusIn(Long editionId, List<EnrollmentStatus> statuses);

    @Query("""
            select e.academicOfferingCycleId as targetId, count(e.id) as total
            from CourseEnrollment e
            where e.academicOfferingCycleId in :editionIds and e.status in :statuses
            group by e.academicOfferingCycleId
            """)
    List<TargetStudentCount> countByEditionIds(@Param("editionIds") Collection<Long> editionIds,
                                               @Param("statuses") Collection<EnrollmentStatus> statuses);

    @Query("""
            select distinct e.academicOfferingCycleId from CourseEnrollment e
            where e.status = :waiting and e.academicOfferingCycleId is not null
            order by e.academicOfferingCycleId
            """)
    List<Long> findEditionIdsWithWaitlist(@Param("waiting") EnrollmentStatus waiting);

    @Query("""
            select distinct e.academicOfferingCycleId from CourseEnrollment e
            where e.course.id = :courseId and e.status = :waiting and e.academicOfferingCycleId is not null
            order by e.academicOfferingCycleId
            """)
    List<Long> findWaitlistedEditionIds(@Param("courseId") Long courseId, @Param("waiting") EnrollmentStatus waiting);

    List<CourseEnrollment> findByAcademicOfferingCycleIdAndStatus(Long academicOfferingCycleId, EnrollmentStatus status);

    @Query("""
            select e.course.id as targetId, count(distinct e.student.id) as total
            from CourseEnrollment e
            where e.course.id in :courseIds and e.status in :statuses
            group by e.course.id
            """)
    List<TargetStudentCount> countStudentsByCourseIds(@Param("courseIds") Collection<Long> courseIds,
                                                      @Param("statuses") Collection<EnrollmentStatus> statuses);

    Optional<CourseEnrollment> findFirstByCourseIdAndStatusOrderByEnrollmentDateAsc(Long courseId, EnrollmentStatus status);

    List<CourseEnrollment> findByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

    List<CourseEnrollment> findByStatusAndIdGreaterThanOrderByIdAsc(EnrollmentStatus status, Long lastId, Pageable pageable);

    @Query("select distinct e.student.id from CourseEnrollment e where e.status in :statuses")
    List<Long> findDistinctStudentIdsByStatusIn(@Param("statuses") Collection<EnrollmentStatus> statuses);

    @Query("""
            select e.id from CourseEnrollment e join e.course c
            left join AcademicOfferingCycle cycle on cycle.id = e.academicOfferingCycleId
            where e.id in :ids
              and coalesce(cycle.teachingMode, c.teachingMode) = com.red_escuela.backend.academicstructure.entity.TeachingMode.ONLINE
            """)
    List<Long> findIdsOfOnlineOnlyEnrollments(@Param("ids") Collection<Long> ids);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CourseEnrollment e where e.id = :id")
    java.util.Optional<CourseEnrollment> findByIdForUpdate(@Param("id") Long id);

    @Query("select count(e) from CourseEnrollment e where e.academicOfferingCycleId = :editionId and (e.status in :attending or (e.status = com.red_escuela.backend.enrollment.entity.EnrollmentStatus.WAITLISTED and e.seatHeldUntil is not null))")
    long countTakenSeats(@Param("editionId") Long editionId, @Param("attending") Collection<EnrollmentStatus> attending);

    @Query("select e.academicOfferingCycleId as targetId, count(e) as total from CourseEnrollment e where e.academicOfferingCycleId in :editionIds and (e.status in :attending or (e.status = com.red_escuela.backend.enrollment.entity.EnrollmentStatus.WAITLISTED and e.seatHeldUntil is not null)) group by e.academicOfferingCycleId")
    List<TargetStudentCount> countTakenSeatsByEditionIds(@Param("editionIds") Collection<Long> editionIds, @Param("attending") Collection<EnrollmentStatus> attending);

    @Query("select e.id from CourseEnrollment e where e.status = com.red_escuela.backend.enrollment.entity.EnrollmentStatus.WAITLISTED and e.seatHeldUntil <= :now order by e.id")
    List<Long> findIdsOfExpiredSeatHolds(@Param("now") java.time.LocalDateTime now);

    interface CourseTermDates {
        java.time.LocalDateTime getStartDate();

        java.time.LocalDateTime getEndDate();
    }

    @Query("select t.startDate as startDate, t.endDate as endDate from CourseEnrollment e join e.course c join c.term t where e.id = :id")
    Optional<CourseTermDates> findCourseTermDates(@Param("id") Long id);

    @Query("select e.id as enrollmentId, e.course.id as targetId from CourseEnrollment e where e.id in :ids")
    List<EnrollmentReminderTargetRow> findReminderTargetRows(@Param("ids") Collection<Long> ids);

    @Query("select e.id as enrollmentId, e.course.name as name from CourseEnrollment e where e.id in :ids")
    List<EnrollmentNameRow> findNameRows(@Param("ids") Collection<Long> ids);

    @Query("""
            select cy.id as id, c.name as name, t.description as termDescription, t.year as termYear, cy.capacity as capacity,
                   cy.coursePeriod.startDate as editionStart,
                   t.startDate as termStart, c.waitlistDeadlineOffsetDays as waitlistDeadlineOffsetDays,
                   count(case when e.status in :occupying or (e.status = :waiting and e.seatHeldUntil is not null) then 1 end) as occupied,
                   count(case when e.status = :waiting and e.seatHeldUntil is null then 1 end) as waiting
            from AcademicOfferingCycle cy join cy.course c join cy.term t
            left join CourseEnrollment e on e.academicOfferingCycleId = cy.id
            where (:editionId is null or cy.id = :editionId) and (:termId is null or t.id = :termId)
            group by cy.id, c.name, t.description, t.year, cy.capacity, cy.coursePeriod.startDate, t.startDate, c.waitlistDeadlineOffsetDays
            having (:editionId is not null or count(case when e.status = :waiting and e.seatHeldUntil is null then 1 end) > 0)
            """)
    List<CourseWaitlistQueueRow> findWaitlistQueueRows(@Param("editionId") Long editionId, @Param("termId") Long termId,
                                                       @Param("occupying") Collection<EnrollmentStatus> occupying,
                                                       @Param("waiting") EnrollmentStatus waiting);

    @Query("""
            select e.id as enrollmentId, st.id as studentId, concat(p.name, ' ', p.lastname) as fullName, p.dni as documentNumber,
                   e.enrollmentDate as joinedAt, e.waitlistPrioritizedAt as prioritizedAt
            from CourseEnrollment e join e.student st join st.person p
            where e.academicOfferingCycleId = :editionId and e.status = :waiting and e.seatHeldUntil is null
            order by e.waitlistPrioritizedAt desc nulls last, e.enrollmentDate asc, e.id asc
            """)
    List<WaitlistEntryRow> findWaitlistEntryRows(@Param("editionId") Long editionId, @Param("waiting") EnrollmentStatus waiting);

    @Query("""
            select distinct e.academicOfferingCycleId
            from CourseEnrollment e join e.student st join st.person p
            where e.status = :waiting and e.seatHeldUntil is null and e.academicOfferingCycleId is not null
              and (lower(concat(p.name, ' ', p.lastname)) like :pattern
                or lower(concat(p.lastname, ' ', p.name)) like :pattern
                or p.dni like :pattern)
            """)
    List<Long> findWaitlistQueueIdsByPerson(@Param("pattern") String pattern, @Param("waiting") EnrollmentStatus waiting);

    @Query("select e.id as enrollmentId, e.student.id as studentId from CourseEnrollment e where e.academicOfferingCycleId = :editionId")
    List<WaitlistEnrollmentStudentRow> findWaitlistEnrollmentStudentRows(@Param("editionId") Long editionId);

    @Query("select e.id from CourseEnrollment e where e.status = :waiting and e.seatHeldUntil is null and e.waitlistExpiryRemindedAt is null and e.academicOfferingCycleId in :editionIds order by e.id")
    List<Long> findWaitlistedIdsToRemind(@Param("editionIds") java.util.Collection<Long> editionIds, @Param("waiting") EnrollmentStatus waiting);

    @Query("select e.id from CourseEnrollment e where e.student.id = :studentId")
    List<Long> findIdsByStudentId(@Param("studentId") Long studentId);

    @Query("select e.student.person.id from CourseEnrollment e where e.id = :id")
    Optional<Long> findStudentPersonIdById(@Param("id") Long id);

    @Query("select e.student.id as studentId, e.course.name as name, cast(e.status as string) as status from CourseEnrollment e where e.student.id in :studentIds and e.status <> com.red_escuela.backend.enrollment.entity.EnrollmentStatus.WAITLIST_EXPIRED order by e.id")
    List<StudentEnrollmentRow> findSummaryRowsByStudentIds(@Param("studentIds") Collection<Long> studentIds);

    @Query("""
            select e.id as enrollmentId, s.id as studentId, p.dni as studentDni, o.id as offeringId, o.name as offeringName
            from CourseEnrollment e join e.student s join s.person p join e.course o
            where e.id in :ids
            """)
    List<EnrollmentHeaderRow> findHeaderRowsByIdIn(@Param("ids") Collection<Long> ids);

    @Query("""
            select e.id as enrollmentId, s.id as studentId, p.dni as studentDni, o.id as offeringId, o.name as offeringName
            from CourseEnrollment e join e.student s join s.person p join e.course o
            where s.id = :studentId
            order by e.id
            """)
    List<EnrollmentHeaderRow> findHeaderRowsByStudentId(@Param("studentId") Long studentId);

    List<CourseEnrollment> findByAcademicOfferingCycleIdAndStatusInOrderById(Long academicOfferingCycleId, List<EnrollmentStatus> statuses);
}
