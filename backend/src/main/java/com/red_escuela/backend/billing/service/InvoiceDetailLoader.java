package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingQuery;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingView;
import com.red_escuela.backend.billing.invoice.service.InvoiceViewLoader;

import com.red_escuela.backend.billing.authorization.domain.PendingInvoiceAuthorization;
import com.red_escuela.backend.billing.authorization.service.PendingInvoiceAuthorizationReader;
import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.repository.BankTransferReceiptRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class InvoiceDetailLoader {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceViewLoader invoiceViewLoader;
    private final BankTransferReceiptRepository bankTransferReceiptRepository;

    private final PendingInvoiceAuthorizationReader pendingAuthorizations;
    private final EnrollmentPaymentStandingQuery standingQuery;
    private final PersonNameFinder personNames;

    public InvoiceDetailLoader(InvoiceRepository invoiceRepository, InvoiceViewLoader invoiceViewLoader,
                               BankTransferReceiptRepository bankTransferReceiptRepository, PendingInvoiceAuthorizationReader pendingAuthorizations,
                               EnrollmentPaymentStandingQuery standingQuery, PersonNameFinder personNames) {
        this.personNames = personNames;
        this.standingQuery = standingQuery;
        this.pendingAuthorizations = pendingAuthorizations;
        this.invoiceRepository = invoiceRepository;
        this.invoiceViewLoader = invoiceViewLoader;
        this.bankTransferReceiptRepository = bankTransferReceiptRepository;
    }

    @Transactional(readOnly = true)
    public List<InvoiceWithReceipts> byCourseEnrollment(Long courseEnrollmentId) {
        return attachReceipts(invoiceRepository.findByCourseEnrollmentIdOrderByPeriod(courseEnrollmentId));
    }

    @Transactional(readOnly = true)
    public List<InvoiceWithReceipts> byProgramEnrollment(Long programEnrollmentId) {
        return attachReceipts(invoiceRepository.findByProgramEnrollmentIdOrderByPeriod(programEnrollmentId));
    }

    @Transactional(readOnly = true)
    public EnrollmentPaymentStandingView findStandingOfCourseEnrollmentOrNull(Long courseEnrollmentId) {
        return standingQuery.findStandingOfCourseEnrollment(courseEnrollmentId).orElse(null);
    }

    @Transactional(readOnly = true)
    public EnrollmentPaymentStandingView findStandingOfProgramEnrollmentOrNull(Long programEnrollmentId) {
        return standingQuery.findStandingOfProgramEnrollment(programEnrollmentId).orElse(null);
    }

    private List<InvoiceWithReceipts> attachReceipts(List<Invoice> invoices) {
        if (invoices.isEmpty()) {
            return List.of();
        }
        List<Long> ids = invoices.stream().map(Invoice::getId).toList();
        Map<Long, List<BankTransferReceipt>> receiptsByInvoiceId = bankTransferReceiptRepository.findByInvoiceIdsWithPeople(ids).stream()
                .collect(Collectors.groupingBy(receipt -> receipt.getInvoice().getId()));
        Map<Long, String> receiptPersonNames = personNames.findFullNamesByPersonId(receiptsByInvoiceId.values().stream().flatMap(List::stream)
                .flatMap(receipt -> Stream.of(receipt.getUploadedByPersonId(), receipt.getReviewedByPersonId())).filter(Objects::nonNull).distinct().toList());
        Map<Long, List<PendingInvoiceAuthorization>> pendingByInvoiceId = pendingAuthorizations.findPendingByInvoiceIdNewestFirst(ids);
        return invoiceViewLoader.loadInvoiceViews(invoices).stream()
                .map(view -> new InvoiceWithReceipts(view, receiptsByInvoiceId.getOrDefault(view.invoice().getId(), List.of()), receiptPersonNames, pendingByInvoiceId.getOrDefault(view.invoice().getId(), List.of())))
                .toList();
    }
}
