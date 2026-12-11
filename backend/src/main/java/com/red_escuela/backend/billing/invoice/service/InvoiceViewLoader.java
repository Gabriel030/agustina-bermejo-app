package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeaderFinder;
import com.red_escuela.backend.enrollment.api.EnrollmentStudentFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class InvoiceViewLoader {

    private final EnrollmentHeaderFinder enrollmentHeaderFinder;
    private final EnrollmentStudentFinder enrollmentStudentFinder;
    private final InvoicePaymentShareSource paymentShareSource;
    private final InvoiceCreditNoteShareSource creditNoteShareSource;

    public InvoiceViewLoader(EnrollmentHeaderFinder enrollmentHeaderFinder, EnrollmentStudentFinder enrollmentStudentFinder,
                             InvoicePaymentShareSource paymentShareSource, InvoiceCreditNoteShareSource creditNoteShareSource) {
        this.enrollmentHeaderFinder = enrollmentHeaderFinder;
        this.enrollmentStudentFinder = enrollmentStudentFinder;
        this.paymentShareSource = paymentShareSource;
        this.creditNoteShareSource = creditNoteShareSource;
    }

    @Transactional(readOnly = true)
    public InvoiceView loadInvoiceView(Invoice invoice) {
        return loadInvoiceViews(List.of(invoice)).get(0);
    }

    @Transactional(readOnly = true)
    public List<InvoiceView> loadInvoiceViews(Collection<Invoice> invoices) {
        if (invoices.isEmpty()) {
            return List.of();
        }
        Map<Long, EnrollmentHeader> programs = enrollmentHeaderFinder.findProgramEnrollmentHeadersById(invoices.stream()
                .flatMap(invoice -> invoice.findProgramEnrollmentId().stream()).distinct().toList());
        Map<Long, EnrollmentHeader> courses = enrollmentHeaderFinder.findCourseEnrollmentHeadersById(invoices.stream()
                .flatMap(invoice -> invoice.findCourseEnrollmentId().stream()).distinct().toList());
        List<Long> invoiceIds = invoices.stream().map(Invoice::getId).toList();
        Map<Long, List<InvoicePaymentShare>> shares = paymentShareSource.findCurrentSharesByInvoiceId(invoiceIds).resolvedByInvoiceId();
        Map<Long, List<InvoiceCreditNoteSourceShare>> creditNotes = creditNoteShareSource.findCurrentCreditNoteSharesByInvoiceId(invoiceIds);
        return invoices.stream()
                .map(invoice -> new InvoiceView(invoice, invoice.findProgramEnrollmentId().map(programs::get).orElse(null),
                        invoice.findCourseEnrollmentId().map(courses::get).orElse(null), shares.getOrDefault(invoice.getId(), List.of()),
                        creditNotes.getOrDefault(invoice.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<EnrollmentHeader> findProgramEnrollmentHeader(Long programEnrollmentId) {
        return enrollmentHeaderFinder.findProgramEnrollmentHeader(programEnrollmentId);
    }

    @Transactional(readOnly = true)
    public Optional<EnrollmentHeader> findCourseEnrollmentHeader(Long courseEnrollmentId) {
        return enrollmentHeaderFinder.findCourseEnrollmentHeader(courseEnrollmentId);
    }

    @Transactional(readOnly = true)
    public List<Long> findProgramEnrollmentIdsOfStudent(Long studentId) {
        return enrollmentStudentFinder.findProgramEnrollmentIdsByStudentId(studentId);
    }

    @Transactional(readOnly = true)
    public List<Long> findCourseEnrollmentIdsOfStudent(Long studentId) {
        return enrollmentStudentFinder.findCourseEnrollmentIdsByStudentId(studentId);
    }
}
