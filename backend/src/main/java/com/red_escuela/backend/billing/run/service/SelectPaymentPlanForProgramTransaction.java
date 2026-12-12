package com.red_escuela.backend.billing.run.service;

import java.time.LocalDate;
import com.red_escuela.backend.billing.service.PaymentPlanSelectionInvoiceIssuingService;
import java.time.Clock;
import com.red_escuela.backend.billing.dto.SelectPaymentPlanRequest;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.exception.PaymentPlanOptionMismatchException;
import com.red_escuela.backend.billing.repository.PaymentPlanSelectionRepository;
import com.red_escuela.backend.billing.operation.CohortPromotionAcquirer;
import com.red_escuela.backend.billing.service.PaymentPlanOptionFinder;
import com.red_escuela.backend.billing.service.PaymentPlanSelectionGuard;
import com.red_escuela.backend.billing.service.ProgramEnrollmentBillingSetup;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;

@Service
public class SelectPaymentPlanForProgramTransaction {
    private final PaymentPlanSelectionRepository paymentPlanSelectionRepository;
    private final PaymentPlanOptionFinder paymentPlanOptionFinder;
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final CurrentActorFinder currentActorFinder;
    private final PaymentPlanSelectionGuard guard;
    private final ProgramEnrollmentBillingSetup programEnrollmentBillingSetup;
    private final CohortPromotionAcquirer cohortPromotionAcquirer;
    private final PaymentPlanSelectionInvoiceIssuingService invoiceGenerationService;
    private final Clock clock;

    public SelectPaymentPlanForProgramTransaction(PaymentPlanSelectionRepository paymentPlanSelectionRepository, PaymentPlanOptionFinder paymentPlanOptionFinder,
                                               ProgramEnrollmentFinder programEnrollmentFinder, CurrentActorFinder currentActorFinder,
                                               PaymentPlanSelectionGuard guard, ProgramEnrollmentBillingSetup programEnrollmentBillingSetup,
                                               CohortPromotionAcquirer cohortPromotionAcquirer,
                                               PaymentPlanSelectionInvoiceIssuingService invoiceGenerationService,
                                               Clock clock) {
        this.invoiceGenerationService = invoiceGenerationService;
        this.paymentPlanSelectionRepository = paymentPlanSelectionRepository;
        this.paymentPlanOptionFinder = paymentPlanOptionFinder;
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.currentActorFinder = currentActorFinder;
        this.guard = guard;
        this.programEnrollmentBillingSetup = programEnrollmentBillingSetup;
        this.cohortPromotionAcquirer = cohortPromotionAcquirer;
        this.clock = clock;
    }

    @Transactional
    public PaymentPlanSelection select(Long programEnrollmentId, SelectPaymentPlanRequest request) {
        ProgramEnrollment programEnrollment = programEnrollmentFinder.requireById(programEnrollmentId);
        guard.validateOwnershipIfStudent(programEnrollment.getStudent().getId(), programEnrollmentId);
        PaymentPlanOption option = paymentPlanOptionFinder.findOrThrow(request.paymentPlanOptionId());
        if (option.getProgramId() == null || !option.getProgramId().equals(programEnrollment.getProgram().getId())) {
            throw new PaymentPlanOptionMismatchException(option.getId());
        }
        guard.requireAnnualUpfrontAvailableForProgram(option);
        guard.requirePlanChangeAllowed(programEnrollmentId);

        boolean isFirstSelection = paymentPlanSelectionRepository.findByProgramEnrollmentIdOrderByEffectiveFrom(programEnrollmentId).isEmpty();

        paymentPlanSelectionRepository.findByProgramEnrollmentIdAndEffectiveToIsNull(programEnrollmentId)
                .ifPresent(previous -> {
                    previous.setEffectiveTo(YearMonth.now(clock).minusMonths(1));
                    paymentPlanSelectionRepository.saveAndFlush(previous);
                });

        PaymentPlanSelection selection = new PaymentPlanSelection();
        selection.setProgramEnrollment(programEnrollment);
        selection.setPaymentPlanOption(option);
        selection.setEffectiveFrom(YearMonth.now(clock));
        selection.setCreatedByPersonId(currentActorFinder.currentPersonId());
        PaymentPlanSelection saved = paymentPlanSelectionRepository.save(selection);
        if (isFirstSelection) {
            cohortPromotionAcquirer.acquireWhenEligible(programEnrollmentFinder.requireBilling(programEnrollmentId), saved);
            programEnrollmentBillingSetup.assignTemplateIfMissing(programEnrollmentId);
            invoiceGenerationService.issueInvoicesForNewPaymentPlan(programEnrollmentFinder.requireBilling(programEnrollmentId), YearMonth.now(clock), LocalDate.now(clock));
        }
        return saved;
    }
}
