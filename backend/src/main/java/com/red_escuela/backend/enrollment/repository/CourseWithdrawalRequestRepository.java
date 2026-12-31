package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequest;
import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CourseWithdrawalRequestRepository extends JpaRepository<CourseWithdrawalRequest, Long> {

    boolean existsByCourseEnrollmentIdAndStatus(Long courseEnrollmentId, CourseWithdrawalRequestStatus status);

    Optional<CourseWithdrawalRequest> findByCourseEnrollmentIdAndStatus(Long courseEnrollmentId, CourseWithdrawalRequestStatus status);

    List<CourseWithdrawalRequest> findByCourseEnrollmentIdOrderByRequestedAtDescIdDesc(Long courseEnrollmentId);

    @Query("select r.courseEnrollment.id from CourseWithdrawalRequest r where r.id = :id")
    Optional<Long> findEnrollmentId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"courseEnrollment", "courseEnrollment.course", "courseEnrollment.student", "courseEnrollment.student.person"})
    @Query("""
            select r from CourseWithdrawalRequest r
            where r.status = com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequestStatus.PENDING
              and (:courseId is null or r.courseEnrollment.course.id = :courseId)
            order by r.requestedAt, r.id
            """)
    List<CourseWithdrawalRequest> findPending(@Param("courseId") Long courseId);

    @EntityGraph(attributePaths = {"courseEnrollment", "courseEnrollment.course", "courseEnrollment.student", "courseEnrollment.student.person"})
    @Query(value = "select r from CourseWithdrawalRequest r where r.status in :statuses order by r.resolvedAt desc, r.id desc",
            countQuery = "select count(r) from CourseWithdrawalRequest r where r.status in :statuses")
    Page<CourseWithdrawalRequest> findResolved(@Param("statuses") Collection<CourseWithdrawalRequestStatus> statuses, Pageable pageable);
}
