package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.invoice.service.CourseAdmissionInvoiceIssuer;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoicePort;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoiceView;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Primary
@Component
public class BillingCourseAdmissionInvoiceAdapter implements CourseAdmissionInvoicePort {

    private static final CourseAdmissionInvoiceView NO_INVOICE = new CourseAdmissionInvoiceView(null, false);

    private final CourseAdmissionInvoiceIssuer issuer;
    private final CurrentBillingModePort billingMode;

    public BillingCourseAdmissionInvoiceAdapter(CourseAdmissionInvoiceIssuer issuer, CurrentBillingModePort billingMode) {
        this.issuer = issuer;
        this.billingMode = billingMode;
    }

    @Override
    public CourseAdmissionInvoiceView issueCourseAdmissionInvoice(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return NO_INVOICE;
        }
        return issuer.issueCourseAdmissionInvoice(studentId, courseId, academicOfferingCycleId, courseStart);
    }

    @Override
    public List<CourseAdmissionInvoiceView> issueCourseAdmissionInvoices(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart,
                                                                         Integer durationMonths) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return List.of();
        }
        return issuer.issueCourseAdmissionInvoices(studentId, courseId, academicOfferingCycleId, courseStart, durationMonths);
    }

    @Override
    public List<CourseAdmissionInvoiceView> issueOrReuseCourseAdmissionInvoices(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart,
                                                                                Integer durationMonths) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return List.of();
        }
        return issuer.issueOrReuseCourseAdmissionInvoices(studentId, courseId, academicOfferingCycleId, courseStart, durationMonths);
    }

    @Override
    public boolean areCourseAdmissionInvoicesSettled(Collection<Long> invoiceIds) {
        return issuer.areCourseAdmissionInvoicesSettled(invoiceIds);
    }

    @Override
    public void assignInvoiceToCourseEnrollment(Long invoiceId, Long courseEnrollmentId) {
        if (billingMode.currentMode() == BillingMode.OFF) {
            return;
        }
        issuer.assignInvoiceToCourseEnrollment(invoiceId, courseEnrollmentId);
    }
}
