package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.note.domain.CreditNoteDestination;
import com.red_escuela.backend.billing.note.domain.CreditNoteLineAmount;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.billing.note.domain.IssueCreditNoteCommand;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.SystemActorExecution;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Component
public class WaitlistExpiryCreditNoteRequester {
    private static final Logger log = LoggerFactory.getLogger(WaitlistExpiryCreditNoteRequester.class);
    private static final String IDEMPOTENCY_KEY_PREFIX = "waitlist-expiry-credit-note-";

    private final WithdrawalInvoiceAccess invoiceAccess;
    private final BillingOperationPipeline pipeline;
    private final IssueCreditNoteOperation operation;
    private final SystemActorExecution systemActor;

    public WaitlistExpiryCreditNoteRequester(WithdrawalInvoiceAccess invoiceAccess, BillingOperationPipeline pipeline, IssueCreditNoteOperation operation,
                                             SystemActorExecution systemActor) {
        this.invoiceAccess = invoiceAccess;
        this.pipeline = pipeline;
        this.operation = operation;
        this.systemActor = systemActor;
    }

    @Transactional(readOnly = true)
    public boolean hasPaidAdmissionInvoice(Long courseEnrollmentId) {
        return paidAdmissionInvoicesOf(courseEnrollmentId).findAny().isPresent();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int requestCreditNotesOfPaidAdmission(Long courseEnrollmentId, String courseName) {
        List<Invoice> paidAdmissions = paidAdmissionInvoicesOf(courseEnrollmentId).toList();
        Long systemPersonId = systemActor.systemPersonId();
        int requested = 0;
        for (Invoice invoice : paidAdmissions) {
            List<CreditNoteLineAmount> lines = invoice.getLines().stream()
                    .filter(line -> !line.calculateCreditableAmount().value().isZero())
                    .map(line -> new CreditNoteLineAmount(line.getLineNumber(), line.calculateCreditableAmount().value()))
                    .toList();
            if (lines.isEmpty()) {
                continue;
            }
            IssueCreditNoteCommand command = new IssueCreditNoteCommand(invoice.getId(), CreditNoteReason.WAITLIST_EXPIRED, justificationOf(courseName), lines,
                    CreditNoteDestination.FREE_CREDIT, systemPersonId, false, null, IDEMPOTENCY_KEY_PREFIX + invoice.getId());
            BillingOperationOutcome<?> outcome = systemActor.callAsSystem(() -> pipeline.runOperation(operation, command));
            log.info("Nota de crédito pedida por vencimiento de lista de espera: inscripcionCurso={}, factura={}, pendienteDeAprobacion={}", courseEnrollmentId, invoice.getId(),
                    outcome instanceof BillingOperationOutcome.AwaitingAuthorization<?>);
            requested++;
        }
        return requested;
    }

    private Stream<Invoice> paidAdmissionInvoicesOf(Long courseEnrollmentId) {
        return invoiceAccess.findInvoicesOfEnrollment(null, courseEnrollmentId).stream()
                .filter(invoice -> invoice.getIssuingReason() != null && invoice.getIssuingReason().isAdmission())
                .filter(invoice -> invoice.getDocumentStatus() == InvoiceDocumentStatus.ISSUED && invoice.getPaymentStatus() == InvoicePaymentStatus.PAID);
    }

    private static String justificationOf(String courseName) {
        return "Venció la lista de espera del curso " + courseName + ": se devuelve lo abonado en la factura de admisión";
    }
}
