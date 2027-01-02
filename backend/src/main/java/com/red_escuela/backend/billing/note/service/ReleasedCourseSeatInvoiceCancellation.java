package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.enrollment.api.CourseSeatHoldInvoiceCancellationPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import com.red_escuela.backend.billing.discount.service.DiscountConsumptionService;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.billing.note.domain.CreditNoteDestination;
import com.red_escuela.backend.billing.note.domain.CreditNoteLineAmount;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.billing.note.domain.IssueCreditNoteCommand;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.SystemActorExecution;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ReleasedCourseSeatInvoiceCancellation implements CourseSeatHoldInvoiceCancellationPort {

    private static final Logger log = LoggerFactory.getLogger(ReleasedCourseSeatInvoiceCancellation.class);
    private static final String IDEMPOTENCY_KEY_PREFIX = "seat-release-credit-note-";

    private final SystemAdmissionInvoiceCancellation invoiceCancellation;
    private final InvoiceCreditAccessService invoices;
    private final BillingOperationPipeline pipeline;
    private final IssueCreditNoteOperation creditOperation;
    private final SystemActorExecution systemActor;
    private final DiscountConsumptionService discountConsumption;

    public ReleasedCourseSeatInvoiceCancellation(SystemAdmissionInvoiceCancellation invoiceCancellation, InvoiceCreditAccessService invoices,
                                                 BillingOperationPipeline pipeline, IssueCreditNoteOperation creditOperation,
                                                 SystemActorExecution systemActor, DiscountConsumptionService discountConsumption) {
        this.invoiceCancellation = invoiceCancellation;
        this.invoices = invoices;
        this.pipeline = pipeline;
        this.creditOperation = creditOperation;
        this.systemActor = systemActor;
        this.discountConsumption = discountConsumption;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void cancelUnpaidInvoicesOfReleasedSeat(Collection<Long> invoiceIds) {
        invoiceIds.stream().distinct().sorted().forEach(invoiceCancellation::cancelWhenUnpaid);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseChargesOfExpiredSeat(Collection<Long> invoiceIds, String courseName) {
        List<Long> ordered = invoiceIds.stream().distinct().sorted().toList();
        discountConsumption.lockEnrollmentsOfDiscountsAppliedOnInvoices(ordered);
        cancelUnpaidInvoicesOfReleasedSeat(ordered);
        ordered.forEach(invoiceId -> returnPaidInvoiceAsCredit(invoiceId, courseName));
    }

    private void returnPaidInvoiceAsCredit(Long invoiceId, String courseName) {
        Invoice invoice = invoices.findInvoice(invoiceId).orElseThrow(() -> new IllegalStateException("Admission invoice not found: " + invoiceId));
        if (invoice.getDocumentStatus() != InvoiceDocumentStatus.ISSUED || invoice.getPaymentStatus() != InvoicePaymentStatus.PAID) {
            return;
        }
        List<CreditNoteLineAmount> lines = invoice.getLines().stream()
                .filter(line -> !line.calculateCreditableAmount().value().isZero())
                .map(line -> new CreditNoteLineAmount(line.getLineNumber(), line.calculateCreditableAmount().value()))
                .toList();
        if (!lines.isEmpty()) {
            IssueCreditNoteCommand command = new IssueCreditNoteCommand(invoiceId, CreditNoteReason.COURSE_SEAT_RELEASED,
                    "Venció la reserva del lugar en el curso " + courseName + ": lo pagado queda como saldo a favor", lines,
                    CreditNoteDestination.FREE_CREDIT, systemActor.systemPersonId(), true, null, IDEMPOTENCY_KEY_PREFIX + invoiceId);
            systemActor.callAsSystem(() -> pipeline.runOperation(creditOperation, command));
            log.info("Saldo a favor por reserva de curso vencida: factura={}", invoiceId);
        }
        invoices.lockInvoice(invoiceId).orElseThrow().releaseChargeKeysOfInvoiceReturnedAsCredit();
    }
}
