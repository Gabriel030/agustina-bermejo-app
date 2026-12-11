package com.red_escuela.backend.billing.run.service;

import java.time.Clock;
import com.red_escuela.backend.billing.dto.SelectPaymentPlanRequest;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.exception.CoursePaymentPlanAlreadySetException;
import com.red_escuela.backend.billing.exception.PaymentPlanOptionMismatchException;
import com.red_escuela.backend.billing.repository.PaymentPlanSelectionRepository;
import com.red_escuela.backend.billing.operation.CohortPromotionAcquirer;
import com.red_escuela.backend.billing.service.PaymentPlanOptionFinder;
import com.red_escuela.backend.billing.service.PaymentPlanSelectionGuard;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import com.red_escuela.backend.billing.service.RecurringFeeWindowService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;

@Service
public class SelectPaymentPlanForCourseTransaction {
    private final PaymentPlanSelectionRepository paymentPlanSelectionRepository;
    private final PaymentPlanOptionFinder paymentPlanOptionFinder;
    private final CourseEnrollmentFinder courseEnrollmentFinder;
    private final CurrentActorFinder currentActorFinder;
    private final PaymentPlanSelectionGuard guard;
    private final RecurringFeeWindowService recurringFeeWindowService;
    private final CohortPromotionAcquirer cohortPromotionAcquirer;
    private final Clock clock;

    public SelectPaymentPlanForCourseTransaction(PaymentPlanSelectionRepository paymentPlanSelectionRepository, PaymentPlanOptionFinder paymentPlanOptionFinder,
                                              CourseEnrollmentFinder courseEnrollmentFinder, CurrentActorFinder currentActorFinder,
                                              PaymentPlanSelectionGuard guard, RecurringFeeWindowService recurringFeeWindowService,
                                              CohortPromotionAcquirer cohortPromotionAcquirer,
                                              Clock clock) {
        this.paymentPlanSelectionRepository = paymentPlanSelectionRepository;
        this.paymentPlanOptionFinder = paymentPlanOptionFinder;
        this.courseEnrollmentFinder = courseEnrollmentFinder;
        this.currentActorFinder = currentActorFinder;
        this.guard = guard;
        this.recurringFeeWindowService = recurringFeeWindowService;
        this.cohortPromotionAcquirer = cohortPromotionAcquirer;
        this.clock = clock;
    }

    @Transactional
    public PaymentPlanSelection select(Long courseEnrollmentId, SelectPaymentPlanRequest request) {
        CourseEnrollment courseEnrollment = courseEnrollmentFinder.requireById(courseEnrollmentId);
        CourseEnrollmentBilling billing = courseEnrollmentFinder.requireBilling(courseEnrollmentId);
        guard.validateOwnershipIfStudent(billing.studentId(), courseEnrollmentId);
        if (paymentPlanSelectionRepository.findByCourseEnrollmentIdAndEffectiveToIsNull(courseEnrollmentId).isPresent()) {
            throw new CoursePaymentPlanAlreadySetException(courseEnrollmentId);
        }
        PaymentPlanOption option = paymentPlanOptionFinder.findOrThrow(request.paymentPlanOptionId());
        if (option.getCourseId() == null || !option.getCourseId().equals(billing.courseId())) {
            throw new PaymentPlanOptionMismatchException(option.getId());
        }
        guard.validateUpfrontWindow(option);

        PaymentPlanSelection selection = new PaymentPlanSelection();
        selection.setCourseEnrollment(courseEnrollment);
        selection.setPaymentPlanOption(option);
        selection.setEffectiveFrom(YearMonth.now(clock));
        if (option.getCadence() == PaymentPlanCadence.ANNUAL_UPFRONT) {
            guard.validateScope(request.scopeMonths(), recurringFeeWindowService.remainingInvoices(billing));
            selection.setScopeMonths(request.scopeMonths());
        }
        selection.setCreatedByPersonId(currentActorFinder.currentPersonId());
        PaymentPlanSelection saved = paymentPlanSelectionRepository.save(selection);
        cohortPromotionAcquirer.acquireWhenEligible(billing, saved);
        return saved;
    }
}
