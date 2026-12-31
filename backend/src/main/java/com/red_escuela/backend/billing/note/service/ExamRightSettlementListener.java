package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.event.ExamRightRefundDueEvent;
import com.red_escuela.backend.billing.invoice.domain.event.InvoicePaidDomainEvent;
import com.red_escuela.backend.billing.invoice.domain.event.InvoicePaymentReviewReleasedEvent;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.billing.note.domain.CancelInvoiceCommand;
import com.red_escuela.backend.billing.note.domain.CreditNoteDestination;
import com.red_escuela.backend.billing.note.domain.CreditNoteLineAmount;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.billing.note.domain.IssueCreditNoteCommand;
import com.red_escuela.backend.billing.note.domain.SystemCancellationOrigin;
import com.red_escuela.backend.billing.note.domain.CreditNote;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.ReversedExamRightCancellation;
import com.red_escuela.backend.billing.operation.SystemActorExecution;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class ExamRightSettlementListener implements ReversedExamRightCancellation {
    private static final String CANCELLATION_JUSTIFICATION = "Derecho de examen sin inscripción: el comprobante fue rechazado";
    private static final String REVERSAL_JUSTIFICATION = "Derecho de examen sin inscripción: el pago se revirtió";
    private static final String REFUND_JUSTIFICATION = "El instituto canceló la mesa de examen: se devuelve el derecho de examen abonado";
    private static final String IDEMPOTENCY_KEY_PREFIX = "exam-board-cancellation-credit-note-";

    private final InvoiceCreditAccessService invoices;
    private final StudentCurrentAccountService accountService;
    private final BillingOperationPipeline pipeline;
    private final CancelInvoiceOperation cancelInvoiceOperation;
    private final IssueCreditNoteOperation issueCreditNoteOperation;
    private final SystemActorExecution systemActor;
    private final ApplicationEventPublisher eventPublisher;

    public ExamRightSettlementListener(InvoiceCreditAccessService invoices, StudentCurrentAccountService accountService,
                                       BillingOperationPipeline pipeline, CancelInvoiceOperation cancelInvoiceOperation,
                                       IssueCreditNoteOperation issueCreditNoteOperation, SystemActorExecution systemActor,
                                       ApplicationEventPublisher eventPublisher) {
        this.invoices = invoices;
        this.accountService = accountService;
        this.pipeline = pipeline;
        this.cancelInvoiceOperation = cancelInvoiceOperation;
        this.issueCreditNoteOperation = issueCreditNoteOperation;
        this.systemActor = systemActor;
        this.eventPublisher = eventPublisher;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @ApplicationModuleListener
    public void cancelReleasedExamRightWhoseReceiptWasRejected(InvoicePaymentReviewReleasedEvent event) {
        cancelIfReleased(event.invoiceId());
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @ApplicationModuleListener
    public void refundExamRightPaidBeforeTheBoardWasCancelled(ExamRightRefundDueEvent event) {
        requestRefundIfBoardCancelled(event.invoiceId());
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @ApplicationModuleListener
    public void refundExamRightPaidAfterTheBoardWasCancelled(InvoicePaidDomainEvent event) {
        requestRefundIfBoardCancelled(event.invoiceId());
    }

    @Override
    @Transactional
    public void cancelReleasedExamRightsReopenedByTheReversal(Collection<Long> reopenedInvoiceIds) {
        for (Long invoiceId : reopenedInvoiceIds) {
            boolean releasedAndOwed = invoices.findInvoice(invoiceId)
                    .filter(invoice -> invoice.isExamRightReleased() && invoice.isPayable()
                            && !invoice.getAmounts().outstandingAmount().value().isZero())
                    .isPresent();
            if (releasedAndOwed) {
                CancelInvoiceCommand command = CancelInvoiceCommand.bySystem(invoiceId, SystemCancellationOrigin.EXAM_REGISTRATION_WITHDRAWN,
                        REVERSAL_JUSTIFICATION);
                CreditNote note = cancelInvoiceOperation.cancelWithoutAllocatingCredit(command);
                cancelInvoiceOperation.domainEventsOf(command, note).forEach(eventPublisher::publishEvent);
            }
        }
    }

    @Transactional
    public boolean cancelIfReleased(Long invoiceId) {
        Optional<Invoice> released = invoices.findInvoice(invoiceId).filter(Invoice::isExamRightReleased);
        if (released.isEmpty()) {
            return false;
        }
        accountService.lockStudentCurrentAccount(released.get().getStudentCurrentAccountId());
        if (invoices.lockInvoice(invoiceId).filter(Invoice::isPayable).isEmpty()) {
            return false;
        }
        pipeline.runOperation(cancelInvoiceOperation, CancelInvoiceCommand.bySystem(invoiceId,
                SystemCancellationOrigin.EXAM_REGISTRATION_WITHDRAWN, CANCELLATION_JUSTIFICATION));
        return true;
    }

    @Transactional
    public boolean requestRefundIfBoardCancelled(Long invoiceId) {
        Optional<Invoice> paid = invoices.findInvoice(invoiceId).filter(Invoice::isPaidExamRightOfCancelledBoard);
        if (paid.isEmpty()) {
            return false;
        }
        Invoice invoice = paid.get();
        List<CreditNoteLineAmount> lines = invoice.getLines().stream()
                .filter(line -> !line.calculateCreditableAmount().value().isZero())
                .map(line -> new CreditNoteLineAmount(line.getLineNumber(), line.calculateCreditableAmount().value()))
                .toList();
        if (lines.isEmpty()) {
            return false;
        }
        IssueCreditNoteCommand command = new IssueCreditNoteCommand(invoiceId, CreditNoteReason.EXAM_BOARD_CANCELLED, REFUND_JUSTIFICATION,
                lines, CreditNoteDestination.FREE_CREDIT, systemActor.systemPersonId(), false, null, IDEMPOTENCY_KEY_PREFIX + invoiceId);
        systemActor.callAsSystem(() -> pipeline.runOperation(issueCreditNoteOperation, command));
        return true;
    }
}
