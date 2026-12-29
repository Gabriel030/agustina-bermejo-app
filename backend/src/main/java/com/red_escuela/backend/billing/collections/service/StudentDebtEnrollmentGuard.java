package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.billing.configuration.domain.LatePaymentTerms;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.invoice.exception.OutstandingDebtBlocksReenrollmentException;
import com.red_escuela.backend.billing.collections.exception.OverdueDebtBlocksNewEnrollmentException;
import com.red_escuela.backend.billing.collections.policy.NewEnrollmentDebtCheck;
import com.red_escuela.backend.billing.invoice.policy.OutstandingDebtFacts;
import com.red_escuela.backend.billing.invoice.service.WithdrawnEnrollmentDebtFactsLoader;
import com.red_escuela.backend.enrollment.api.EnrollmentDebtGuardPort;
import com.red_escuela.backend.shared.domain.policy.PolicySet;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class StudentDebtEnrollmentGuard implements EnrollmentDebtGuardPort {

    private final WithdrawnEnrollmentDebtFactsLoader withdrawnDebtFacts;
    private final StudentOverdueDebtFinder overdueDebtFinder;
    private final BillingConfigurationReader configurationReader;
    private final CurrentBillingModePort billingMode;
    private final PolicySet<OutstandingDebtFacts> reenrollmentDebtPolicySet;
    private final PolicySet<NewEnrollmentDebtCheck> newEnrollmentDebtPolicySet;
    private final ReenrollmentBlockAnnouncer blockAnnouncer;
    private final Clock clock;

    public StudentDebtEnrollmentGuard(WithdrawnEnrollmentDebtFactsLoader withdrawnDebtFacts, StudentOverdueDebtFinder overdueDebtFinder, BillingConfigurationReader configurationReader,
                                      CurrentBillingModePort billingMode, PolicySet<OutstandingDebtFacts> reenrollmentDebtPolicySet,
                                      PolicySet<NewEnrollmentDebtCheck> newEnrollmentDebtPolicySet,
                                      ReenrollmentBlockAnnouncer blockAnnouncer, Clock clock) {
        this.withdrawnDebtFacts = withdrawnDebtFacts;
        this.overdueDebtFinder = overdueDebtFinder;
        this.configurationReader = configurationReader;
        this.billingMode = billingMode;
        this.reenrollmentDebtPolicySet = reenrollmentDebtPolicySet;
        this.newEnrollmentDebtPolicySet = newEnrollmentDebtPolicySet;
        this.blockAnnouncer = blockAnnouncer;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public void verifyNoOutstandingDebt(Long studentId) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        OutstandingDebtFacts facts = withdrawnDebtFacts.loadFactsOf(studentId);
        if (facts.hasOpenInvoiceOfWithdrawnEnrollmentInPendingRequest()) {
            blockAnnouncer.announce(studentId, today);
        }
        reenrollmentDebtPolicySet.evaluateAllRules(facts).throwIfDenied(OutstandingDebtBlocksReenrollmentException::new);
        boolean blockWhenOverdue = configurationReader.findLatePaymentSettingsEffectiveOn(today).map(LatePaymentTerms::blockNewEnrollmentsWhenOverdue).orElse(true);
        NewEnrollmentDebtCheck check = new NewEnrollmentDebtCheck(studentId, blockWhenOverdue,
                blockWhenOverdue && overdueDebtFinder.hasOverdueDebt(studentId, today));
        newEnrollmentDebtPolicySet.evaluateAllRules(check).throwIfDenied(OverdueDebtBlocksNewEnrollmentException::new);
    }
}
