package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.dto.MeEnrollmentBillingStatusResponse;
import com.red_escuela.backend.billing.service.InvoiceDetailLoader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeaderFinder;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentNotFoundException;
import com.red_escuela.backend.billing.exception.NotOwnEnrollmentException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OwnCourseEnrollmentBillingStatusReader {
    private final EnrollmentHeaderFinder enrollmentFinder;
    private final InvoiceDetailLoader invoiceDetailLoader;

    public OwnCourseEnrollmentBillingStatusReader(EnrollmentHeaderFinder enrollmentFinder, InvoiceDetailLoader invoiceDetailLoader) {
        this.enrollmentFinder = enrollmentFinder;
        this.invoiceDetailLoader = invoiceDetailLoader;
    }

    @Transactional(readOnly = true)
    public MeEnrollmentBillingStatusResponse readOwnCourseEnrollmentBillingStatus(Long studentId, Long enrollmentId) {
        EnrollmentHeader enrollment = enrollmentFinder.findCourseEnrollmentHeader(enrollmentId)
                .orElseThrow(() -> new CourseEnrollmentNotFoundException(enrollmentId));
        if (!enrollment.studentId().equals(studentId)) {
            throw new NotOwnEnrollmentException(studentId, enrollmentId);
        }
        return MeEnrollmentBillingStatusResponse.ofCourse(enrollment, invoiceDetailLoader.findStandingOfCourseEnrollmentOrNull(enrollmentId), invoiceDetailLoader.byCourseEnrollment(enrollmentId));
    }
}
