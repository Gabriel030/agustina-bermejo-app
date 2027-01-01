package com.red_escuela.backend.enrollment.api;

import java.time.LocalDate;

public interface CourseAdmissionInvoicePort {

    CourseAdmissionInvoiceView issueCourseAdmissionInvoice(Long studentId, Long courseId, LocalDate courseStart);

    void assignInvoiceToCourseEnrollment(Long invoiceId, Long courseEnrollmentId);
}
