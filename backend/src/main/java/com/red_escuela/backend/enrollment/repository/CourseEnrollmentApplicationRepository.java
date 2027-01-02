package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import java.util.List;
import java.util.Optional;

public interface CourseEnrollmentApplicationRepository extends JpaRepository<CourseEnrollmentApplication, Long> {

    @Modifying(flushAutomatically = true)
    @Query("update CourseEnrollmentApplication a set a.paymentReceiptId = :receiptId where a.id = :applicationId")
    int linkPaymentReceipt(@Param("applicationId") Long applicationId, @Param("receiptId") Long receiptId);

    Optional<CourseEnrollmentApplication> findByPaymentReceiptId(Long paymentReceiptId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from CourseEnrollmentApplication a where (a.invoiceId = :invoiceId or :invoiceId member of a.admissionInvoiceIds) and a.courseEnrollment is null and a.cancelledAt is null order by a.id desc")
    List<CourseEnrollmentApplication> findLockedPendingByInvoiceId(@org.springframework.data.repository.query.Param("invoiceId") Long invoiceId);

    @org.springframework.data.jpa.repository.Query("select count(a) > 0 from CourseEnrollmentApplication a where (a.invoiceId = :invoiceId or :invoiceId member of a.admissionInvoiceIds) and a.courseEnrollment is null and a.cancelledAt is null")
    boolean existsPendingByInvoiceId(@org.springframework.data.repository.query.Param("invoiceId") Long invoiceId);

    @Query("select a from CourseEnrollmentApplication a join a.courseEnrollment e where (a.invoiceId = :invoiceId or :invoiceId member of a.admissionInvoiceIds) and e.status = com.red_escuela.backend.enrollment.entity.EnrollmentStatus.WAITLISTED and e.seatHeldUntil is not null and a.cancelledAt is null order by a.id desc")
    List<CourseEnrollmentApplication> findHeldByInvoiceId(@Param("invoiceId") Long invoiceId);

    @Query("select a from CourseEnrollmentApplication a where a.courseEnrollment.id = :courseEnrollmentId and a.cancelledAt is null order by a.id desc")
    List<CourseEnrollmentApplication> findActiveByCourseEnrollmentId(@Param("courseEnrollmentId") Long courseEnrollmentId);

    @Query("select a from CourseEnrollmentApplication a left join a.courseEnrollment e where a.academicOfferingCycleId = :editionId and a.cancelledAt is null and (e is null or e.status in :statuses) order by a.id")
    List<CourseEnrollmentApplication> findActiveByEditionIdAndStatusIn(@Param("editionId") Long editionId, @Param("statuses") Collection<EnrollmentStatus> statuses);

    List<CourseEnrollmentApplication> findByStudentIdOrderByIdDesc(Long studentId);

    @Query("select a.paymentReceiptId from CourseEnrollmentApplication a where a.student.id = :studentId and a.course.id = :courseId and a.paymentReceiptId is not null")
    List<Long> findPaymentReceiptIdsByStudentIdAndCourseId(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Query("select a.invoiceId from CourseEnrollmentApplication a where a.courseEnrollment.id = :courseEnrollmentId and a.invoiceId is not null order by a.id desc")
    List<Long> findInvoiceIdsByCourseEnrollmentId(@org.springframework.data.repository.query.Param("courseEnrollmentId") Long courseEnrollmentId);
}
