package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontRequestWithdrawalDiscarder;
import com.red_escuela.backend.billing.discount.service.DiscountConsumptionService;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLine;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.note.domain.CancelInvoiceCommand;
import com.red_escuela.backend.billing.note.domain.CancelInvoicesAfterWithdrawalCommand;
import com.red_escuela.backend.billing.note.domain.CreditNoteDestination;
import com.red_escuela.backend.billing.note.domain.CreditNoteLineAmount;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.billing.note.domain.CreditedInvoiceFacts;
import com.red_escuela.backend.billing.note.domain.IssueCreditNoteCommand;
import com.red_escuela.backend.billing.note.domain.SystemCancellationOrigin;
import com.red_escuela.backend.billing.note.domain.WithdrawalCancellationItem;
import com.red_escuela.backend.billing.note.domain.WithdrawalCancellationPlan;
import com.red_escuela.backend.billing.note.domain.WithdrawalCancellationPlanner;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.enrollment.api.CourseSuspensionMoney;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.LinkedHashMap;
import java.util.Set;

@Service
public class SuspendedCourseSettlement {
    private static final String DRAFT_DISCARD_PROCESS = "WITHDRAWAL_DRAFT_DISCARD";
    private static final String DRAFT_DISCARD_REASON = "Curso suspendido: período que no se dicta";
    private static final String FEE_CANCELLATION_JUSTIFICATION = "Curso suspendido: la matrícula de un año que no empezó no se cobra";
    private static final String CREDIT_JUSTIFICATION = "Curso suspendido: ";
    private static final YearMonth NOTHING_CONSUMED = YearMonth.of(1970, 1);

    private record StudentCharges(List<Invoice> invoices, YearMonth consumedUpTo) {
    }

    private final WithdrawalInvoiceAccess invoiceAccess;
    private final BillingOperationPipeline pipeline;
    private final CancelInvoicesAfterWithdrawalOperation cancelOperation;
    private final CancelInvoiceOperation cancelInvoiceOperation;
    private final IssueCreditNoteOperation creditOperation;
    private final CreditNoteActorResolver actorResolver;
    private final StudentCurrentAccountService accountService;
    private final DiscountConsumptionService discountConsumption;
    private final AnnualUpfrontRequestWithdrawalDiscarder annualRequestDiscarder;

    public SuspendedCourseSettlement(WithdrawalInvoiceAccess invoiceAccess, BillingOperationPipeline pipeline,
                                     CancelInvoicesAfterWithdrawalOperation cancelOperation, CancelInvoiceOperation cancelInvoiceOperation,
                                     IssueCreditNoteOperation creditOperation, CreditNoteActorResolver actorResolver,
                                     StudentCurrentAccountService accountService, DiscountConsumptionService discountConsumption,
                                     AnnualUpfrontRequestWithdrawalDiscarder annualRequestDiscarder) {
        this.invoiceAccess = invoiceAccess;
        this.pipeline = pipeline;
        this.cancelOperation = cancelOperation;
        this.cancelInvoiceOperation = cancelInvoiceOperation;
        this.creditOperation = creditOperation;
        this.actorResolver = actorResolver;
        this.accountService = accountService;
        this.discountConsumption = discountConsumption;
        this.annualRequestDiscarder = annualRequestDiscarder;
    }

    @Transactional(readOnly = true)
    public CourseSuspensionMoney previewSettlement(List<Long> courseEnrollmentIds, List<Long> admissionInvoiceIds, YearMonth lastDictatedMonth, LocalDate suspendedOn) {
        int cancelled = 0;
        int blocked = 0;
        Money toCancel = Money.zero(Currency.ARS);
        Money toCredit = Money.zero(Currency.ARS);
        Set<Long> creditedAccounts = new LinkedHashSet<>();
        for (StudentCharges charges : findChargesByStudent(courseEnrollmentIds, admissionInvoiceIds, lastDictatedMonth)) {
            List<Invoice> invoices = charges.invoices();
            YearMonth consumedUpTo = charges.consumedUpTo();
            Set<Long> pending = findPendingRequests(invoices);
            WithdrawalCancellationPlan plan = planOf(invoices, pending, consumedUpTo, suspendedOn);
            Set<Long> cancellable = new LinkedHashSet<>(plan.automaticInvoiceIds());
            plan.requestItems().forEach(item -> cancellable.add(item.invoiceId()));
            for (Invoice invoice : invoices) {
                if (cancellable.contains(invoice.getId())) {
                    cancelled++;
                    toCancel = toCancel.plus(sumOf(invoice, plan.automaticInvoiceIds().contains(invoice.getId())
                            ? invoice.getLines() : laterInstallmentLines(invoice, consumedUpTo)));
                } else if (isBlocking(invoice, pending, consumedUpTo)) {
                    blocked++;
                } else if (isCreditable(invoice, consumedUpTo)) {
                    toCredit = toCredit.plus(sumOf(invoice, laterInstallmentLines(invoice, consumedUpTo)));
                    creditedAccounts.add(invoice.getStudentCurrentAccountId());
                }
            }
        }
        return new CourseSuspensionMoney(true, cancelled, toCancel, creditedAccounts.size(), toCredit, blocked);
    }

    @Transactional
    public void settle(List<Long> courseEnrollmentIds, List<Long> admissionInvoiceIds, YearMonth lastDictatedMonth, LocalDate suspendedOn, String reason) {
        courseEnrollmentIds.forEach(id -> discountConsumption.lockEnrollmentsOfDiscountsAppliedOnInvoices(invoiceAccess.findInvoiceIdsOfEnrollment(null, id)));
        discountConsumption.lockEnrollmentsOfDiscountsAppliedOnInvoices(admissionInvoiceIds);
        Stream.concat(courseEnrollmentIds.stream().flatMap(id -> invoiceAccess.findAccountIdsOfEnrollment(null, id).stream()),
                        findUnlinkedInvoices(admissionInvoiceIds).stream().map(Invoice::getStudentCurrentAccountId))
                .distinct().sorted().forEach(accountService::lockStudentCurrentAccount);
        findChargesByStudent(courseEnrollmentIds, admissionInvoiceIds, lastDictatedMonth)
                .forEach(charges -> settleInvoices(charges.invoices(), charges.consumedUpTo(), suspendedOn, reason));
    }

    private List<StudentCharges> findChargesByStudent(List<Long> courseEnrollmentIds, List<Long> admissionInvoiceIds, YearMonth lastDictatedMonth) {
        Stream<StudentCharges> linked = courseEnrollmentIds.stream()
                .map(id -> new StudentCharges(invoiceAccess.findInvoicesOfEnrollment(null, id), lastDictatedMonth));
        Stream<StudentCharges> unlinked = findUnlinkedInvoices(admissionInvoiceIds).stream()
                .collect(Collectors.groupingBy(Invoice::getStudentCurrentAccountId, LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(invoices -> new StudentCharges(invoices, NOTHING_CONSUMED));
        return Stream.concat(linked, unlinked).toList();
    }

    private List<Invoice> findUnlinkedInvoices(List<Long> admissionInvoiceIds) {
        return invoiceAccess.findInvoicesById(admissionInvoiceIds).stream()
                .filter(invoice -> invoice.getLines().stream().allMatch(line -> line.getCourseEnrollmentId() == null))
                .toList();
    }

    private void settleInvoices(List<Invoice> invoices, YearMonth lastDictatedMonth, LocalDate suspendedOn, String reason) {
        WithdrawalCancellationPlan plan = planOf(invoices, findPendingRequests(invoices), lastDictatedMonth, suspendedOn);
        List<Invoice> paidInAdvance = invoices.stream().filter(invoice -> isCreditable(invoice, lastDictatedMonth)).toList();
        annualRequestDiscarder.discardAwaitingPaymentOnWithdrawal(plan.awaitingPaymentInvoiceIds());
        invoiceAccess.discardDraftInvoices(plan.draftInvoiceIds(), DRAFT_DISCARD_REASON, StatusChangeActor.ofProcess(DRAFT_DISCARD_PROCESS));
        if (!plan.requestItems().isEmpty()) {
            cancelLaterInstallments(plan.requestItems(), suspendedOn);
        }
        plan.automaticInvoiceIds().forEach(invoiceId -> pipeline.runOperation(cancelInvoiceOperation,
                CancelInvoiceCommand.bySystem(invoiceId, SystemCancellationOrigin.FUTURE_ENROLLMENT_FEE_ON_WITHDRAWAL, FEE_CANCELLATION_JUSTIFICATION)));
        paidInAdvance.forEach(invoice -> creditLaterInstallments(invoice, lastDictatedMonth, reason));
    }

    private void cancelLaterInstallments(List<WithdrawalCancellationItem> items, LocalDate suspendedOn) {
        pipeline.runOperation(cancelOperation, new CancelInvoicesAfterWithdrawalCommand(items, suspendedOn, actorResolver.currentPersonId(),
                actorResolver.currentActorAppliesAdjustmentsWithoutApproval(), null));
    }

    private void creditLaterInstallments(Invoice invoice, YearMonth lastDictatedMonth, String reason) {
        List<CreditNoteLineAmount> lines = laterInstallmentLines(invoice, lastDictatedMonth).stream()
                .map(line -> new CreditNoteLineAmount(line.getLineNumber(), line.calculateCreditableAmount().value())).toList();
        pipeline.runOperation(creditOperation, new IssueCreditNoteCommand(invoice.getId(), CreditNoteReason.COURSE_SUSPENDED, CREDIT_JUSTIFICATION + reason,
                lines, CreditNoteDestination.FREE_CREDIT, actorResolver.currentPersonId(), actorResolver.currentActorAppliesAdjustmentsWithoutApproval(), null));
    }

    private Set<Long> findPendingRequests(List<Invoice> invoices) {
        return invoiceAccess.findInvoiceIdsWithPendingAuthorizationRequest(invoices.stream().map(Invoice::getId).toList());
    }

    private WithdrawalCancellationPlan planOf(List<Invoice> invoices, Set<Long> pending, YearMonth lastDictatedMonth, LocalDate suspendedOn) {
        return new WithdrawalCancellationPlanner(lastDictatedMonth, suspendedOn, invoiceAccess::findTermStartOfTemplate).planFor(invoices, pending);
    }

    private boolean isBlocking(Invoice invoice, Set<Long> pending, YearMonth lastDictatedMonth) {
        if (invoice.getDocumentStatus() != InvoiceDocumentStatus.ISSUED || laterInstallmentLines(invoice, lastDictatedMonth).isEmpty()) {
            return false;
        }
        boolean unpaidWithPayments = invoice.getPaymentStatus() != InvoicePaymentStatus.PAID
                && !CreditedInvoiceFacts.of(invoice).paidAmount().value().isZero();
        return invoice.getPaymentStatus() == InvoicePaymentStatus.PAYMENT_UNDER_REVIEW || pending.contains(invoice.getId()) || unpaidWithPayments;
    }

    private boolean isCreditable(Invoice invoice, YearMonth lastDictatedMonth) {
        return invoice.getDocumentStatus() == InvoiceDocumentStatus.ISSUED && invoice.getPaymentStatus() == InvoicePaymentStatus.PAID
                && !laterInstallmentLines(invoice, lastDictatedMonth).isEmpty();
    }

    private List<InvoiceLine> laterInstallmentLines(Invoice invoice, YearMonth lastDictatedMonth) {
        return invoice.getLines().stream()
                .filter(line -> line.getFeeType() == FeeType.MONTHLY_INSTALLMENT && line.getPeriod().isAfter(lastDictatedMonth))
                .filter(line -> !line.calculateCreditableAmount().value().isZero())
                .toList();
    }

    private Money sumOf(Invoice invoice, List<InvoiceLine> lines) {
        List<Money> amounts = new ArrayList<>();
        lines.forEach(line -> amounts.add(line.calculateCreditableAmount().value()));
        return amounts.stream().reduce(Money.zero(invoice.getCurrency()), Money::plus);
    }
}
