package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.billing.exception.ChargeRejectedException;
import com.red_escuela.backend.billing.exception.DuplicateChargeException;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingResult;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoicePort;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoiceView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Service
public class CourseAdmissionInvoiceIssuer implements CourseAdmissionInvoicePort {

    private final InvoiceIssuingService invoiceIssuingService;
    private final InvoiceRepository invoiceRepository;
    private final Clock clock;

    public CourseAdmissionInvoiceIssuer(InvoiceIssuingService invoiceIssuingService, InvoiceRepository invoiceRepository, Clock clock) {
        this.invoiceIssuingService = invoiceIssuingService;
        this.invoiceRepository = invoiceRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public CourseAdmissionInvoiceView issueCourseAdmissionInvoice(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart) {
        return issue(InvoiceIssuingRequestFactory.createCourseAdmissionRequest(studentId, courseId, academicOfferingCycleId, courseStart, LocalDate.now(clock)));
    }

    @Override
    @Transactional
    public List<CourseAdmissionInvoiceView> issueCourseAdmissionInvoices(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart,
                                                                         Integer durationMonths) {
        LocalDate today = LocalDate.now(clock);
        return InvoiceIssuingRequestFactory.courseAdmissionPeriods(courseStart, today, durationMonths).stream()
                .map(period -> issue(InvoiceIssuingRequestFactory.createCourseAdmissionRequest(studentId, courseId, academicOfferingCycleId, courseStart, today, period)))
                .toList();
    }

    @Override
    @Transactional
    public List<CourseAdmissionInvoiceView> issueOrReuseCourseAdmissionInvoices(Long studentId, Long courseId, Long academicOfferingCycleId,
                                                                                LocalDate courseStart, Integer durationMonths) {
        LocalDate today = LocalDate.now(clock);
        return InvoiceIssuingRequestFactory.courseAdmissionPeriods(courseStart, today, durationMonths).stream()
                .map(period -> issueOrReuse(InvoiceIssuingRequestFactory.createCourseAdmissionRequest(studentId, courseId, academicOfferingCycleId, courseStart, today, period)))
                .toList();
    }

    private CourseAdmissionInvoiceView issueOrReuse(InvoiceIssuingRequest request) {
        return switch (invoiceIssuingService.issueInvoiceInCallerTransaction(request)) {
            case InvoiceIssuingResult.InvoiceIssued issued -> viewOf(issued.invoice());
            case InvoiceIssuingResult.InvoiceIssuingRejected rejected -> throw new ChargeRejectedException(rejected.evaluationResult());
            case InvoiceIssuingResult.InvoiceAlreadyIssued duplicated -> viewOf(invoiceRepository.findById(duplicated.invoiceId()).orElseThrow());
        };
    }

    private static CourseAdmissionInvoiceView viewOf(Invoice invoice) {
        return new CourseAdmissionInvoiceView(invoice.getId(), invoice.isPayable());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean areCourseAdmissionInvoicesSettled(Collection<Long> invoiceIds) {
        return invoiceIds.stream().map(invoiceId -> invoiceRepository.findById(invoiceId).orElseThrow())
                .noneMatch(invoice -> invoice.isPayable() || invoice.getPaymentStatus() == InvoicePaymentStatus.CANCELLED);
    }

    private CourseAdmissionInvoiceView issue(InvoiceIssuingRequest request) {
        Invoice invoice = switch (invoiceIssuingService.issueInvoiceInCallerTransaction(request)) {
            case InvoiceIssuingResult.InvoiceIssued issued -> issued.invoice();
            case InvoiceIssuingResult.InvoiceIssuingRejected rejected -> throw new ChargeRejectedException(rejected.evaluationResult());
            case InvoiceIssuingResult.InvoiceAlreadyIssued duplicated -> throw new DuplicateChargeException("course admission");
        };
        return new CourseAdmissionInvoiceView(invoice.getId(), invoice.isPayable());
    }

    @Override
    @Transactional
    public void assignInvoiceToCourseEnrollment(Long invoiceId, Long courseEnrollmentId) {
        invoiceRepository.findById(invoiceId).orElseThrow().assignInvoiceToCourseEnrollment(courseEnrollmentId);
    }
}
