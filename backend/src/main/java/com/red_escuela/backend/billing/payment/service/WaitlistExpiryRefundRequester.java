package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.account.domain.StudentCurrentAccount;
import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.events.CreditNoteIssuedEvent;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.SystemActorExecution;
import com.red_escuela.backend.billing.payment.domain.RefundDestination;
import com.red_escuela.backend.billing.payment.domain.RefundEligibility;
import com.red_escuela.backend.billing.payment.domain.RefundPlanOutcome;
import com.red_escuela.backend.billing.payment.operation.IssueRefundCommand;
import com.red_escuela.backend.billing.payment.operation.IssueRefundOperation;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.policy.PolicyViolation;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class WaitlistExpiryRefundRequester {
    private static final Logger log = LoggerFactory.getLogger(WaitlistExpiryRefundRequester.class);
    private static final String IDEMPOTENCY_KEY_PREFIX = "waitlist-expiry-refund-";

    private final InvoiceCreditAccessService invoices;
    private final StudentCurrentAccountService accountService;
    private final RefundPreviewService refundPreview;
    private final RefundRequestRecorder recorder;
    private final Clock clock;
    private final BillingOperationPipeline pipeline;
    private final IssueRefundOperation issueOperation;
    private final SystemActorExecution systemActor;

    public WaitlistExpiryRefundRequester(InvoiceCreditAccessService invoices, StudentCurrentAccountService accountService, RefundPreviewService refundPreview,
                                         RefundRequestRecorder recorder, Clock clock,
                                         BillingOperationPipeline pipeline, IssueRefundOperation issueOperation, SystemActorExecution systemActor) {
        this.invoices = invoices;
        this.accountService = accountService;
        this.refundPreview = refundPreview;
        this.recorder = recorder;
        this.clock = clock;
        this.pipeline = pipeline;
        this.issueOperation = issueOperation;
        this.systemActor = systemActor;
    }

    @Transactional
    public boolean requestRefundOf(CreditNoteIssuedEvent event) {
        Long accountId = invoices.findAccountIdOf(event.invoiceId()).orElseThrow(() -> new IllegalStateException("Invoice not found: " + event.invoiceId()));
        StudentCurrentAccount account = accountService.findStudentCurrentAccountById(accountId).orElseThrow();
        Long studentId = account.getStudentId();
        Currency currency = account.getCurrency();
        Money creditNoteAmount = Money.of(event.totalAmount(), currency);
        RefundEligibility eligibility = refundPreview.describeEligibilityOf(studentId, currency);
        Money available = eligibility.availableToRefund().value();
        Money amount = creditNoteAmount.isGreaterThan(available) ? available : creditNoteAmount;
        if (amount.isZero()) {
            log.warn("Devolución por anulación del instituto no pedida: la nota de crédito {} ya no tiene saldo a favor disponible", event.creditNoteNumber());
            return false;
        }
        RefundPlanOutcome plan = recorder.evaluatePlanFor(account, amount, RefundDestination.none(), null, LocalDate.now(clock));
        if (!plan.isAllowed()) {
            log.warn("Devolución por anulación del instituto no pedida: nota de crédito={}, motivos={}", event.creditNoteNumber(),
                    plan.violations().stream().map(PolicyViolation::code).toList());
            return false;
        }
        RefundDestination destination = plan.parts().get(0).destination();
        IssueRefundCommand command = new IssueRefundCommand(studentId, amount, destination.account(), destination.holder(), systemActor.systemPersonId(), false, null,
                IDEMPOTENCY_KEY_PREFIX + event.creditNoteId());
        BillingOperationOutcome<?> outcome = systemActor.callAsSystem(() -> pipeline.runOperation(issueOperation, command));
        log.info("Devolución pedida por anulación del instituto: notaDeCredito={}, alumno={}, monto={}, pendienteDeAprobacion={}", event.creditNoteNumber(), studentId,
                amount.amount(), outcome instanceof BillingOperationOutcome.AwaitingAuthorization<?>);
        return true;
    }
}
