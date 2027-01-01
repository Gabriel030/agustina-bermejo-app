package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.academicstructure.api.CourseEditionInstallmentsPort;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class CourseEditionInstallmentsAdapter implements CourseEditionInstallmentsPort {

    private final CourseEnrollmentFinder courseEnrollmentFinder;
    private final InvoiceRepository invoiceRepository;

    public CourseEditionInstallmentsAdapter(CourseEnrollmentFinder courseEnrollmentFinder,
                                            InvoiceRepository invoiceRepository) {
        this.courseEnrollmentFinder = courseEnrollmentFinder;
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasIssuedInstallments(Long editionId) {
        List<Long> enrollmentIds = courseEnrollmentFinder.findIdsByEditionId(editionId);
        return !enrollmentIds.isEmpty()
                && invoiceRepository.existsForCourseEnrollments(enrollmentIds, InvoicePaymentStatus.CANCELLED);
    }
}
