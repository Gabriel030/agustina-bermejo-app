package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.account.service.CurrentAccountAllocationService;
import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.events.CreditNoteIssuedEvent;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.billing.note.domain.CancelInvoiceCommand;
import com.red_escuela.backend.billing.note.domain.CancelMonthlyRunInvoicesCommand;
import com.red_escuela.backend.billing.note.domain.CreditNote;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.billing.note.exception.CreditNoteInvoiceNotFoundException;
import com.red_escuela.backend.billing.operation.BillingOperation;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import com.red_escuela.backend.shared.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

@Component
public class CancelMonthlyRunInvoicesOperation implements BillingOperation<CancelMonthlyRunInvoicesCommand, List<CreditNote>> {
    private static final Logger log = LoggerFactory.getLogger(CancelMonthlyRunInvoicesOperation.class);

    private final InvoiceCreditAccessService invoices;
    private final StudentCurrentAccountService accountService;
    private final CurrentAccountAllocationService allocationService;
    private final CancelInvoiceOperation cancelInvoiceOperation;
    private final Clock clock;

    public CancelMonthlyRunInvoicesOperation(InvoiceCreditAccessService invoices, StudentCurrentAccountService accountService,
                                             CurrentAccountAllocationService allocationService, CancelInvoiceOperation cancelInvoiceOperation, Clock clock) {
        this.invoices = invoices;
        this.accountService = accountService;
        this.allocationService = allocationService;
        this.cancelInvoiceOperation = cancelInvoiceOperation;
        this.clock = clock;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.CANCEL_MONTHLY_RUN_INVOICES;
    }

    @Override
    public Class<CancelMonthlyRunInvoicesCommand> contextType() {
        return CancelMonthlyRunInvoicesCommand.class;
    }

    @Override
    public List<String> validationMoments() {
        return List.of(cancelInvoiceOperation.validationMoments().get(0));
    }

    @Override
    public List<Class<? extends DomainEvent>> publishedEventTypes() {
        return List.of(CreditNoteIssuedEvent.class);
    }

    @Override
    public void requireValidContext(CancelMonthlyRunInvoicesCommand command) {
        command.invoiceIds().forEach(invoiceId -> cancelInvoiceOperation.requireValidContext(cancellationOf(command, invoiceId)));
    }

    @Override
    public List<CreditNote> processOperation(CancelMonthlyRunInvoicesCommand command) {
        List<CreditNote> notes = new ArrayList<>();
        TreeSet<Long> accountIds = new TreeSet<>();
        for (Long invoiceId : command.invoiceIds()) {
            accountIds.add(invoices.findAccountIdOf(invoiceId).orElseThrow(() -> new CreditNoteInvoiceNotFoundException(invoiceId)));
            notes.add(cancelInvoiceOperation.cancelWithoutAllocatingCredit(cancellationOf(command, invoiceId)));
        }
        StatusChangeActor actor = StatusChangeActor.ofPerson(command.requestedByPersonId());
        accountIds.forEach(accountId -> allocationService.allocateAccountCreditToOldestInvoices(accountService.lockStudentCurrentAccount(accountId), LocalDate.now(clock), actor));
        log.info("Anulación por lote de la corrida mensual: corrida={}, vistaPrevia={}, facturas={}", command.monthlyInvoiceRunId(), command.previewId(), notes.size());
        return notes;
    }

    @Override
    public List<? extends DomainEvent> domainEventsOf(CancelMonthlyRunInvoicesCommand command, List<CreditNote> notes) {
        return notes.stream().map(note -> CreditNoteIssuedEvent.issuedFor(note.getId(), note.getCreditNoteNumber().value(), note.getInvoiceId(), note.getInvoiceNumber(),
                invoices.findAccountOwnerPersonId(note.getInvoiceId()).orElseThrow(), command.requestedByPersonId(), note.getReason().name(),
                note.getTotalAmount().value().amount(), note.getCurrency().name(), note.getIssueDate())).toList();
    }

    private CancelInvoiceCommand cancellationOf(CancelMonthlyRunInvoicesCommand command, Long invoiceId) {
        return CancelInvoiceCommand.byPerson(invoiceId, CreditNoteReason.CANCELLATION, command.reason(), command.requestedByPersonId(), true);
    }
}
