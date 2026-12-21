package com.red_escuela.backend.billing.run.service;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.billing.note.domain.CancelInvoiceCommand;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.billing.note.domain.CreditedInvoiceFacts;
import com.red_escuela.backend.billing.note.exception.CreditNoteInvoiceNotFoundException;
import com.red_escuela.backend.billing.note.policy.InvoiceCancellationContext;
import com.red_escuela.backend.billing.note.repository.CreditNoteRepository;
import com.red_escuela.backend.billing.note.service.LateFeeAnnulmentOnInstallmentCancellation;
import com.red_escuela.backend.billing.payment.repository.GatewayCheckoutRepository;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItem;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationLine;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationSkipReason;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunItemRepository;
import com.red_escuela.backend.shared.domain.policy.PolicySet;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Component
public class MonthlyRunCancellationAssessor {
    private final MonthlyInvoiceRunItemRepository items;
    private final InvoiceCreditAccessService invoices;
    private final GatewayCheckoutRepository gatewayCheckouts;
    private final CreditNoteRepository creditNotes;
    private final PolicySet<InvoiceCancellationContext> cancellationPolicies;
    private final LateFeeAnnulmentOnInstallmentCancellation lateFeeAnnulment;
    private final Clock clock;

    public MonthlyRunCancellationAssessor(MonthlyInvoiceRunItemRepository items, InvoiceCreditAccessService invoices, GatewayCheckoutRepository gatewayCheckouts,
                                          CreditNoteRepository creditNotes, PolicySet<InvoiceCancellationContext> cancellationPolicies,
                                          LateFeeAnnulmentOnInstallmentCancellation lateFeeAnnulment, Clock clock) {
        this.items = items;
        this.invoices = invoices;
        this.gatewayCheckouts = gatewayCheckouts;
        this.creditNotes = creditNotes;
        this.cancellationPolicies = cancellationPolicies;
        this.lateFeeAnnulment = lateFeeAnnulment;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<MonthlyRunCancellationLine> assessInvoicesOf(Long monthlyRunId, Long personId) {
        return items.findByMonthlyInvoiceRunIdOrderByIdAsc(monthlyRunId).stream().map(MonthlyInvoiceRunItem::getInvoiceIds).filter(Objects::nonNull)
                .flatMap(List::stream).distinct().sorted().map(invoiceId -> assess(invoiceId, personId)).toList();
    }

    private MonthlyRunCancellationLine assess(Long invoiceId, Long personId) {
        Invoice invoice = invoices.findInvoice(invoiceId).orElseThrow(() -> new CreditNoteInvoiceNotFoundException(invoiceId));
        MonthlyRunCancellationSkipReason skipReason = skipReasonOf(invoice, personId);
        String stateKey = invoiceId + ":" + invoice.getDocumentStatus() + ":" + invoice.getPaymentStatus() + ":" + plain(invoice.getAmounts().paidAmount().value().amount())
                + ":" + plain(invoice.getAmounts().outstandingAmount().value().amount()) + ":" + skipReason;
        return new MonthlyRunCancellationLine(invoiceId, invoice.getInvoiceNumber() == null ? null : invoice.getInvoiceNumber().value(), invoice.getAmounts().outstandingAmount(),
                skipReason, stateKey);
    }

    private MonthlyRunCancellationSkipReason skipReasonOf(Invoice invoice, Long personId) {
        if (invoice.getPaymentStatus() == InvoicePaymentStatus.CANCELLED || invoice.getDocumentStatus() == InvoiceDocumentStatus.DISCARDED) {
            return MonthlyRunCancellationSkipReason.ALREADY_CANCELLED;
        }
        if (invoice.getDocumentStatus() != InvoiceDocumentStatus.ISSUED) {
            return MonthlyRunCancellationSkipReason.NOT_ISSUED;
        }
        if (invoice.getPaymentStatus() == InvoicePaymentStatus.PAID) {
            return MonthlyRunCancellationSkipReason.PAID;
        }
        if (invoice.getPaymentStatus() == InvoicePaymentStatus.PAYMENT_UNDER_REVIEW) {
            return MonthlyRunCancellationSkipReason.UNDER_REVIEW;
        }
        if (!creditNotes.findByInvoiceIdNewestFirst(invoice.getId()).isEmpty()) {
            return MonthlyRunCancellationSkipReason.WITH_CREDIT_NOTE;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (gatewayCheckouts.findByInvoiceIdOrderByIdAsc(invoice.getId()).stream().anyMatch(checkout -> checkout.getExpiresAt() == null || checkout.getExpiresAt().isAfter(now))) {
            return MonthlyRunCancellationSkipReason.GATEWAY_COLLECTION;
        }
        if (!lateFeeAnnulment.findPaymentReviewViolationsOf(invoice.getId()).isEmpty()) {
            return MonthlyRunCancellationSkipReason.UNDER_REVIEW;
        }
        CancelInvoiceCommand command = CancelInvoiceCommand.byPerson(invoice.getId(), CreditNoteReason.CANCELLATION, "Vista previa de anulación por lote", personId, true);
        boolean denied = !cancellationPolicies.evaluateAllRules(new InvoiceCancellationContext(command, CreditedInvoiceFacts.of(invoice))).violations().isEmpty();
        return denied ? MonthlyRunCancellationSkipReason.NOT_CANCELLABLE : null;
    }

    private static String plain(java.math.BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
