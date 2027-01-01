package com.red_escuela.backend.enrollment.api;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface CourseAdmissionInvoicePort {

    CourseAdmissionInvoiceView issueCourseAdmissionInvoice(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart);

    List<CourseAdmissionInvoiceView> issueCourseAdmissionInvoices(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart,
                                                                  Integer durationMonths);

    List<CourseAdmissionInvoiceView> issueOrReuseCourseAdmissionInvoices(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart,
                                                                         Integer durationMonths);

    boolean areCourseAdmissionInvoicesSettled(Collection<Long> invoiceIds);

    void assignInvoiceToCourseEnrollment(Long invoiceId, Long courseEnrollmentId);
}
