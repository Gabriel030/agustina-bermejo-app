package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.dto.MeEnrollmentBillingStatusResponse;
import com.red_escuela.backend.billing.service.InvoiceDetailLoader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeaderFinder;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.billing.exception.NotOwnEnrollmentException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OwnProgramEnrollmentBillingStatusReader {
    private final EnrollmentHeaderFinder enrollmentFinder;
    private final InvoiceDetailLoader invoiceDetailLoader;

    public OwnProgramEnrollmentBillingStatusReader(EnrollmentHeaderFinder enrollmentFinder, InvoiceDetailLoader invoiceDetailLoader) {
        this.enrollmentFinder = enrollmentFinder;
        this.invoiceDetailLoader = invoiceDetailLoader;
    }

    @Transactional(readOnly = true)
    public MeEnrollmentBillingStatusResponse readOwnProgramEnrollmentBillingStatus(Long studentId, Long enrollmentId) {
        EnrollmentHeader enrollment = enrollmentFinder.findProgramEnrollmentHeader(enrollmentId)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(enrollmentId));
        if (!enrollment.studentId().equals(studentId)) {
            throw new NotOwnEnrollmentException(studentId, enrollmentId);
        }
        return MeEnrollmentBillingStatusResponse.ofProgram(enrollment, invoiceDetailLoader.findStandingOfProgramEnrollmentOrNull(enrollmentId), invoiceDetailLoader.byProgramEnrollment(enrollmentId));
    }
}
