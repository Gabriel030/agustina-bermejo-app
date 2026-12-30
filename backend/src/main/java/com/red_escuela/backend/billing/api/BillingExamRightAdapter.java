package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.collections.service.ExamFeeOverdueDebtGuard;
import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.configuration.domain.ExamRightRule;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.exception.ChargeRejectedException;
import com.red_escuela.backend.billing.invoice.domain.ExamRightRelease;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.domain.event.ExamRightRefundDueEvent;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingResult;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingRequestFactory;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingService;
import com.red_escuela.backend.billing.note.domain.SystemCancellationOrigin;
import com.red_escuela.backend.billing.note.domain.CancelInvoiceCommand;
import com.red_escuela.backend.billing.note.service.CancelInvoiceOperation;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import com.red_escuela.backend.billing.pricing.exception.NoEffectivePriceException;
import com.red_escuela.backend.billing.pricing.service.PriceReader;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.ExamRightContext;
import com.red_escuela.backend.shared.module.ExamRightPort;
import com.red_escuela.backend.shared.module.ExamRightQuote;
import com.red_escuela.backend.shared.module.ExamRightStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
public class BillingExamRightAdapter implements ExamRightPort {

    private static final String CHARGE_DESCRIPTION = "Derecho de examen";
    private static final String CANCELLATION_JUSTIFICATION = "Baja de la inscripción a la mesa de examen";

    private final BillingConfigurationReader configurationReader;
    private final CurrentBillingModePort billingMode;
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final ProgramProgressReader programProgressReader;
    private final PriceReader priceReader;
    private final StudentOverdueDebtFinder overdueDebtFinder;
    private final ExamFeeOverdueDebtGuard overdueDebtGuard;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceIssuingService invoiceIssuingService;
    private final BillingOperationPipeline pipeline;
    private final CancelInvoiceOperation cancelInvoiceOperation;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public BillingExamRightAdapter(BillingConfigurationReader configurationReader, CurrentBillingModePort billingMode,
                                ProgramEnrollmentFinder programEnrollmentFinder, ProgramProgressReader programProgressReader, PriceReader priceReader,
                                StudentOverdueDebtFinder overdueDebtFinder, ExamFeeOverdueDebtGuard overdueDebtGuard, InvoiceRepository invoiceRepository,
                                InvoiceIssuingService invoiceIssuingService, BillingOperationPipeline pipeline,
                                   CancelInvoiceOperation cancelInvoiceOperation,
                                   ApplicationEventPublisher eventPublisher, Clock clock) {
        this.configurationReader = configurationReader;
        this.billingMode = billingMode;
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.programProgressReader = programProgressReader;
        this.priceReader = priceReader;
        this.overdueDebtFinder = overdueDebtFinder;
        this.overdueDebtGuard = overdueDebtGuard;
        this.invoiceRepository = invoiceRepository;
        this.invoiceIssuingService = invoiceIssuingService;
        this.pipeline = pipeline;
        this.cancelInvoiceOperation = cancelInvoiceOperation;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public ExamRightQuote quote(ExamRightContext context) {
        LocalDate today = LocalDate.now(clock);
        Optional<ExamRightRule> rule = activeRule(today);
        if (rule.isEmpty()) {
            return ExamRightQuote.notApplicable();
        }
        ExamRightStatus status = statusOf(context, rule.get(), today);
        LocalDate lastFreeDay = context.courseworkApprovedOn() == null ? null : rule.get().lastFreeDay(context.courseworkApprovedOn());
        if (status == ExamRightStatus.FREE) {
            return ExamRightQuote.freeUntil(lastFreeDay);
        }
        Money amount = priceOf(programEnrollmentFinder.requireBilling(context.programEnrollmentId()), today).map(NonNegativeMoney::value).orElse(null);
        return new ExamRightQuote(status, lastFreeDay, amount, overdueDebtFinder.hasOverdueDebt(context.studentId(), today));
    }

    @Override
    @Transactional(readOnly = true)
    public void requireIssuable(ExamRightContext context) {
        LocalDate today = LocalDate.now(clock);
        Optional<ExamRightRule> rule = activeRule(today);
        if (rule.isEmpty() || !statusOf(context, rule.get(), today).isCharged()) {
            return;
        }
        overdueDebtGuard.verifyExamFeeMayBeIssued(context.studentId(), FeeType.EXAM_FEE);
        if (priceOf(programEnrollmentFinder.requireBilling(context.programEnrollmentId()), today).isEmpty()) {
            throw new NoEffectivePriceException(FeeType.EXAM_FEE, today);
        }
    }

    @Override
    @Transactional
    public void charge(ExamRightContext context, Long examBoardRegistrationId) {
        List<Invoice> previous = invoiceRepository.findByExamBoardRegistration(examBoardRegistrationId, FeeType.EXAM_FEE);
        List<Invoice> live = previous.stream().filter(invoice -> invoice.getPaymentStatus() != InvoicePaymentStatus.CANCELLED).toList();
        live.forEach(Invoice::clearExamRightRelease);
        LocalDate today = LocalDate.now(clock);
        Optional<ExamRightRule> rule = activeRule(today);
        if (!live.isEmpty() || rule.isEmpty() || !statusOf(context, rule.get(), today).isCharged()) {
            return;
        }
        ProgramEnrollmentBilling enrollment = programEnrollmentFinder.requireBilling(context.programEnrollmentId());
        NonNegativeMoney amount = priceOf(enrollment, today).orElseThrow(() -> new NoEffectivePriceException(FeeType.EXAM_FEE, today));
        var request = InvoiceIssuingRequestFactory.createProgramAdHocRequest(enrollment, FeeType.EXAM_FEE, today, amount, CHARGE_DESCRIPTION,
                context.subjectId(), examBoardRegistrationId, "exam-right:" + examBoardRegistrationId + ":" + previous.size());
        if (invoiceIssuingService.issueInvoiceInCallerTransaction(request) instanceof InvoiceIssuingResult.InvoiceIssuingRejected rejected) {
            throw new ChargeRejectedException(rejected.evaluationResult());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Money issuedFee(Long examBoardRegistrationId) {
        return invoiceRepository.findByExamBoardRegistration(examBoardRegistrationId, FeeType.EXAM_FEE).stream()
                .filter(invoice -> invoice.getPaymentStatus() != InvoicePaymentStatus.CANCELLED)
                .findFirst()
                .map(invoice -> invoice.getAmounts().total().value())
                .orElse(null);
    }

    @Override
    @Transactional
    public void release(Long examBoardRegistrationId) {
        releaseFees(examBoardRegistrationId, ExamRightRelease.STUDENT_WITHDRAWAL);
    }

    @Override
    @Transactional
    public void releaseForCancelledBoard(Long examBoardRegistrationId) {
        releaseFees(examBoardRegistrationId, ExamRightRelease.BOARD_CANCELLED);
    }

    private void releaseFees(Long examBoardRegistrationId, ExamRightRelease release) {
        invoiceRepository.findByExamBoardRegistration(examBoardRegistrationId, FeeType.EXAM_FEE).stream()
                .filter(invoice -> invoice.getPaymentStatus() != InvoicePaymentStatus.CANCELLED)
                .forEach(invoice -> releaseFee(invoice, release));
    }

    private void releaseFee(Invoice invoice, ExamRightRelease release) {
        if (invoice.isPayable()) {
            cancel(invoice.getId());
            return;
        }
        invoice.markExamRightReleased(release);
        if (invoice.isPaidExamRightOfCancelledBoard()) {
            eventPublisher.publishEvent(new ExamRightRefundDueEvent(invoice.getId()));
        }
    }

    private void cancel(Long invoiceId) {
        CancelInvoiceCommand command = CancelInvoiceCommand.bySystem(invoiceId, SystemCancellationOrigin.EXAM_REGISTRATION_WITHDRAWN,
                CANCELLATION_JUSTIFICATION);
        pipeline.runOperation(cancelInvoiceOperation, command).resultOrThrowIfAwaitingAuthorization(
                requestId -> new IllegalStateException("A system cancellation never waits for authorization: " + requestId));
    }

    private Optional<ExamRightRule> activeRule(LocalDate date) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return Optional.empty();
        }
        return configurationReader.findExamRightRuleEffectiveOn(date).filter(ExamRightRule::issuanceEnabled);
    }

    private ExamRightStatus statusOf(ExamRightContext context, ExamRightRule rule, LocalDate today) {
        if (programProgressReader.hasOnlyFinalExamsLeft(context.programEnrollmentId())) {
            return ExamRightStatus.NO_LONGER_PAYS_TUITION;
        }
        if (rule.freeMonths() == 0) {
            return ExamRightStatus.ALWAYS_CHARGED;
        }
        if (context.courseworkApprovedOn() == null || !today.isAfter(rule.lastFreeDay(context.courseworkApprovedOn()))) {
            return ExamRightStatus.FREE;
        }
        return ExamRightStatus.PERIOD_EXPIRED;
    }

    private Optional<NonNegativeMoney> priceOf(ProgramEnrollmentBilling enrollment, LocalDate date) {
        return priceReader.findPriceVersionEffectiveOn(OfferingReference.ofProgram(enrollment.programId()), FeeType.EXAM_FEE, date)
                .map(resolution -> resolution.finalAmount());
    }
}
