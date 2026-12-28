package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.account.domain.InvoiceSettlement;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionStatus;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.domain.EarlyPaymentCreditGrant;
import com.red_escuela.backend.billing.discount.domain.EarlyPaymentDeadline;
import com.red_escuela.backend.billing.discount.domain.EarlyPaymentQuote;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.discount.repository.EarlyPaymentCreditGrantRepository;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLine;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.billing.note.domain.CreditNote;
import com.red_escuela.backend.billing.note.domain.CreditNoteDestination;
import com.red_escuela.backend.billing.note.domain.CreditNoteLineAmount;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.billing.note.domain.IssueCreditNoteCommand;
import com.red_escuela.backend.billing.note.service.IssueCreditNoteOperation;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.SystemActorExecution;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class EarlyPaymentCreditGranter {
    private static final Logger log = LoggerFactory.getLogger(EarlyPaymentCreditGranter.class);
    private static final String IDEMPOTENCY_KEY_PREFIX = "early-payment-credit-";
    private static final DateTimeFormatter DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InvoiceCreditAccessService invoiceAccess;
    private final DiscountDefinitionRepository definitionRepository;
    private final EarlyPaymentCreditGrantRepository grantRepository;
    private final BillingOperationPipeline pipeline;
    private final IssueCreditNoteOperation operation;
    private final SystemActorExecution systemActor;
    private final Clock clock;

    public EarlyPaymentCreditGranter(InvoiceCreditAccessService invoiceAccess, DiscountDefinitionRepository definitionRepository,
                                     EarlyPaymentCreditGrantRepository grantRepository, BillingOperationPipeline pipeline, IssueCreditNoteOperation operation,
                                     SystemActorExecution systemActor, Clock clock) {
        this.invoiceAccess = invoiceAccess;
        this.definitionRepository = definitionRepository;
        this.grantRepository = grantRepository;
        this.pipeline = pipeline;
        this.operation = operation;
        this.systemActor = systemActor;
        this.clock = clock;
    }

    @Transactional
    public int grantCreditsOfSettledInvoice(Long invoiceId, InvoiceSettlement settlement) {
        Optional<Invoice> found = invoiceAccess.findInvoice(invoiceId);
        if (found.isEmpty() || !isPaidMonthlyInstallment(found.get())) {
            return 0;
        }
        List<DiscountDefinition> rules = definitionRepository.findByDiscountTypeAndStatusOrderByIdAsc(DiscountDefinitionType.EARLY_PAYMENT, DiscountDefinitionStatus.ACTIVE);
        Invoice invoice = found.get();
        int granted = 0;
        for (InvoiceLine line : invoice.getLines()) {
            if (grantCreditOfLine(invoice, line, rules, settlement)) {
                granted++;
            }
        }
        return granted;
    }

    private boolean grantCreditOfLine(Invoice invoice, InvoiceLine line, List<DiscountDefinition> rules, InvoiceSettlement settlement) {
        if (line.getFeeType() != FeeType.MONTHLY_INSTALLMENT || line.getPeriod() == null) {
            return false;
        }
        if (EarlyPaymentDeadline.isPastDueDate(settlement.paymentDate(), invoice.getDueDate())) {
            return false;
        }
        if (grantRepository.existsByInvoiceLineIdAndPaymentAllocationId(line.getId(), settlement.allocationId())) {
            return false;
        }
        NonNegativeMoney appliedDiscount = discountAlreadyAppliedTo(line);
        Optional<EarlyPaymentQuote> quote = bestQuoteOf(line, appliedDiscount, rules, settlement.paymentDate());
        if (quote.isEmpty()) {
            return false;
        }
        EarlyPaymentQuote creditable = quote.get().cappedTo(line.calculateCreditableAmount());
        if (creditable.credit().value().isZero()) {
            return false;
        }
        CreditNote note = issueCreditNote(invoice, line, creditable, settlement);
        EarlyPaymentCreditGrant grant = EarlyPaymentCreditGrant.record(invoice.getId(), line.getId(), note.getId(), creditable.discountDefinitionId(), settlement.allocationId(),
                creditable.saving(), creditable.appliedDiscount(), creditable.credit(), LocalDateTime.now(clock));
        grantRepository.save(grant);
        log.info("Crédito por pronto pago: factura={}, renglon={}, notaDeCredito={}, ahorroDelProntoPago={}, descuentoAplicado={}, credito={}", invoice.getInvoiceNumber().value(),
                line.getLineNumber(), note.getCreditNoteNumber().value(), creditable.saving().value().amount(), creditable.appliedDiscount().value().amount(),
                creditable.credit().value().amount());
        return true;
    }

    private NonNegativeMoney discountAlreadyAppliedTo(InvoiceLine line) {
        BigDecimal alreadyCredited = grantRepository.sumCreditAmountByInvoiceLineId(line.getId());
        NonNegativeMoney earlyPaymentCredited = NonNegativeMoney.of(alreadyCredited, line.getCurrency());
        return line.getDiscountAmount().plus(earlyPaymentCredited);
    }

    private Optional<EarlyPaymentQuote> bestQuoteOf(InvoiceLine line, NonNegativeMoney appliedDiscount, List<DiscountDefinition> rules, LocalDate paymentDate) {
        return rules.stream()
                .filter(rule -> rule.isAvailableForAcquisitionOn(paymentDate))
                .filter(rule -> EarlyPaymentDeadline.isMetBy(paymentDate, line.getPeriod(), rule.getEarlyPaymentLimitDay()))
                .map(rule -> EarlyPaymentQuote.of(rule.getId(), rule.getCalculation(), Optional.ofNullable(rule.getCapPerInvoice()), line.getAmount(), appliedDiscount))
                .flatMap(Optional::stream)
                .max(Comparator.comparing(quote -> quote.credit().value().amount()));
    }

    private CreditNote issueCreditNote(Invoice invoice, InvoiceLine line, EarlyPaymentQuote quote, InvoiceSettlement settlement) {
        CreditNoteLineAmount lineAmount = new CreditNoteLineAmount(line.getLineNumber(), quote.credit().value());
        String idempotencyKey = IDEMPOTENCY_KEY_PREFIX + line.getId() + "-" + settlement.allocationId();
        IssueCreditNoteCommand command = new IssueCreditNoteCommand(invoice.getId(), CreditNoteReason.EARLY_PAYMENT_DISCOUNT, justificationOf(invoice, line, settlement),
                List.of(lineAmount), CreditNoteDestination.FREE_CREDIT, systemActor.systemPersonId(), true, null, idempotencyKey);
        return systemActor.callAsSystem(() -> pipeline.runOperation(operation, command))
                .resultOrThrowIfAwaitingAuthorization(requestId -> new IllegalStateException("The early payment credit note unexpectedly awaits authorization: request " + requestId));
    }

    private static boolean isPaidMonthlyInstallment(Invoice invoice) {
        return invoice.getInvoiceType() == InvoiceType.MONTHLY_INSTALLMENT
                && !invoice.getIssuingReason().isUpfrontInstallment()
                && invoice.getDocumentStatus() == InvoiceDocumentStatus.ISSUED
                && invoice.getPaymentStatus() == InvoicePaymentStatus.PAID;
    }

    private static String justificationOf(Invoice invoice, InvoiceLine line, InvoiceSettlement settlement) {
        String paymentDay = DAY_MONTH_YEAR.format(settlement.paymentDate());
        return "Descuento por pronto pago: la cuota " + line.getPeriod() + " se pagó el " + paymentDay + " (" + invoice.getInvoiceNumber().value() + ")";
    }
}
