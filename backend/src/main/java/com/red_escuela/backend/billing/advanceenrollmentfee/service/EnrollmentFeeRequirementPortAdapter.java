package com.red_escuela.backend.billing.advanceenrollmentfee.service;

import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.academicstructure.api.AcademicOfferingFinder;
import com.red_escuela.backend.billing.planning.domain.EnrollmentFeeRequirementScope;
import com.red_escuela.backend.billing.service.EnrollmentFeeRequirementService;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeObligationView;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPort;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPurpose;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class EnrollmentFeeRequirementPortAdapter implements EnrollmentFeeRequirementPort {

    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final AcademicOfferingFinder academicOfferingFinder;
    private final EnrollmentFeeRequirementService requirementService;
    private final CurrentBillingModePort billingMode;

    public EnrollmentFeeRequirementPortAdapter(ProgramEnrollmentFinder programEnrollmentFinder, AcademicOfferingFinder academicOfferingFinder,
                                               EnrollmentFeeRequirementService requirementService, CurrentBillingModePort billingMode) {
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.academicOfferingFinder = academicOfferingFinder;
        this.requirementService = requirementService;
        this.billingMode = billingMode;
    }

    @Override
    @Transactional
    public void requireForTerm(Long programEnrollmentId, Long termId, EnrollmentFeeRequirementPurpose purpose) {
        if (!chargesLocalDebt()) {
            return;
        }
        requirementService.requireForTerm(programEnrollmentFinder.requireBilling(programEnrollmentId), academicOfferingFinder.findTerm(termId), scopeOf(purpose));
    }

    @Override
    @Transactional
    public void requireForCurrentPeriod(Long programEnrollmentId, EnrollmentFeeRequirementPurpose purpose) {
        if (!chargesLocalDebt()) {
            return;
        }
        requirementService.requireForCurrentPeriod(programEnrollmentFinder.requireBilling(programEnrollmentId), scopeOf(purpose));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EnrollmentFeeObligationView> statusOf(Long programEnrollmentId) {
        var enrollment = programEnrollmentFinder.requireBilling(programEnrollmentId);
        if (!chargesLocalDebt()) {
            return List.of();
        }
        return requirementService.statusOf(enrollment).stream()
                .map(obligation -> new EnrollmentFeeObligationView(obligation.templateId(), obligation.slot(), obligation.slotCount(), obligation.periodFrom(),
                        obligation.periodTo(), obligation.statusName(), obligation.invoiceId(), obligation.dueDate(), obligation.remainingBalance(),
                        obligation.satisfied(), obligation.advance()))
                .toList();
    }

    private boolean chargesLocalDebt() {
        return billingMode.currentMode() == BillingMode.FULL;
    }

    private EnrollmentFeeRequirementScope scopeOf(EnrollmentFeeRequirementPurpose purpose) {
        return switch (purpose) {
            case SUBJECT_ENROLLMENT -> EnrollmentFeeRequirementScope.SUBJECT_ENROLLMENT;
            case EXAM_REGISTRATION -> EnrollmentFeeRequirementScope.EXAM_REGISTRATION;
        };
    }
}
