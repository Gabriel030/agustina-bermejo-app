package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockRule;
import com.red_escuela.backend.billing.debtblock.exception.FinalExamRegistrationBlockedByDebtException;
import com.red_escuela.backend.billing.debtblock.exception.SubjectEnrollmentBlockedByDebtException;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockRuleRepository;
import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder.OverdueDocumentsDetail;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockDecision;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockMode;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.OptionalInt;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class DebtBlockGuardPortAdapter implements DebtBlockGuardPort {

    private final CurrentBillingModePort billingMode;
    private final DebtBlockRuleRepository ruleRepository;
    private final DebtBlockExceptionRepository exceptionRepository;
    private final StudentOverdueDebtFinder overdueDebtFinder;
    private final Clock clock;

    public DebtBlockGuardPortAdapter(CurrentBillingModePort billingMode, DebtBlockRuleRepository ruleRepository, DebtBlockExceptionRepository exceptionRepository,
                                     StudentOverdueDebtFinder overdueDebtFinder, Clock clock) {
        this.billingMode = billingMode;
        this.ruleRepository = ruleRepository;
        this.exceptionRepository = exceptionRepository;
        this.overdueDebtFinder = overdueDebtFinder;
        this.clock = clock;
    }

    @Override
    public void verifyAllowed(Long studentId, DebtBlockContext context, DebtBlockOverride override) {
        verifyAllowedWhilePaying(studentId, context, override, Set.of());
    }

    @Override
    public void verifyAllowedInTerm(Long studentId, DebtBlockContext context, DebtBlockOverride override, Long termId) {
        verifyAllowedInTermWhilePaying(studentId, context, override, termId, Set.of());
    }

    @Override
    public void verifyAllowedWhilePaying(Long studentId, DebtBlockContext context, DebtBlockOverride override, Collection<Long> invoiceIdsBeingPaid) {
        verifyAllowedInTermWhilePaying(studentId, context, override, null, invoiceIdsBeingPaid);
    }

    @Override
    public DebtBlockDecision decideInTerm(Long studentId, DebtBlockContext context, DebtBlockOverride override, Long termId) {
        Standing standing = standingOf(studentId, context, override, termId, Set.of());
        return switch (standing.kind()) {
            case NOT_CHECKED -> DebtBlockDecision.notChecked();
            case EXCEPTION_IN_EFFECT -> DebtBlockDecision.allowedByException(
                    exceptionRepository.findLatestExpiryInEffect(studentId, context, termId, LocalDateTime.now(clock)).orElse(null));
            case WITHIN_ALLOWANCE, OVER_ALLOWANCE -> decisionWithDebtDetail(studentId, standing);
        };
    }

    private DebtBlockDecision decisionWithDebtDetail(Long studentId, Standing standing) {
        boolean allowed = standing.kind() == StandingKind.WITHIN_ALLOWANCE;
        if (standing.overdue() == 0) {
            return DebtBlockDecision.of(allowed, 0, Money.zero(Currency.ARS), false);
        }
        OverdueDocumentsDetail detail = overdueDebtFinder.describeOverdueDocumentsCountingPendingReceipts(studentId, LocalDate.now(clock), standing.countedTypes());
        return DebtBlockDecision.of(allowed, standing.overdue(), Money.of(detail.arsOutstandingAmount(), Currency.ARS), detail.anyUnderReview());
    }

    private void verifyAllowedInTermWhilePaying(Long studentId, DebtBlockContext context, DebtBlockOverride override, Long termId, Collection<Long> invoiceIdsBeingPaid) {
        Standing standing = standingOf(studentId, context, override, termId, Set.copyOf(invoiceIdsBeingPaid));
        if (standing.kind() == StandingKind.OVER_ALLOWANCE) {
            throw blockedBy(context, studentId, standing.overdue(), standing.allowed());
        }
    }

    private Standing standingOf(Long studentId, DebtBlockContext context, DebtBlockOverride override, Long termId, Set<Long> invoiceIdsBeingPaid) {
        if (billingMode.currentMode() != BillingMode.FULL || override.mode() == DebtBlockMode.NEVER) {
            return Standing.notChecked();
        }
        DebtBlockRule rule = ruleRepository.findById(context).orElse(null);
        OptionalInt allowed = allowedOverdueDocuments(rule, override);
        if (allowed.isEmpty()) {
            return Standing.notChecked();
        }
        if (exceptionRepository.existsInEffect(studentId, context, termId, LocalDateTime.now(clock))) {
            return Standing.exceptionInEffect();
        }
        Set<String> countedTypes = rule == null ? Set.of() : rule.countedTypeNames();
        int overdue = overdueDebtFinder.countOverdueDocumentsCountingPendingReceipts(studentId, LocalDate.now(clock), countedTypes, invoiceIdsBeingPaid);
        StandingKind kind = overdue > allowed.getAsInt() ? StandingKind.OVER_ALLOWANCE : StandingKind.WITHIN_ALLOWANCE;
        return new Standing(kind, overdue, allowed.getAsInt(), countedTypes);
    }

    private enum StandingKind {
        NOT_CHECKED, EXCEPTION_IN_EFFECT, WITHIN_ALLOWANCE, OVER_ALLOWANCE
    }

    private record Standing(StandingKind kind, int overdue, int allowed, Set<String> countedTypes) {

        static Standing notChecked() {
            return new Standing(StandingKind.NOT_CHECKED, 0, 0, Set.of());
        }

        static Standing exceptionInEffect() {
            return new Standing(StandingKind.EXCEPTION_IN_EFFECT, 0, 0, Set.of());
        }
    }

    private OptionalInt allowedOverdueDocuments(DebtBlockRule rule, DebtBlockOverride override) {
        if (override.mode() == DebtBlockMode.OWN_CAP) {
            return OptionalInt.of(override.cap());
        }
        if (rule == null) {
            return OptionalInt.of(0);
        }
        return rule.isBlocks() ? OptionalInt.of(rule.getMaxOverdueDocuments()) : OptionalInt.empty();
    }

    private RuntimeException blockedBy(DebtBlockContext context, Long studentId, int overdue, int allowed) {
        return context == DebtBlockContext.SUBJECT_ENROLLMENT
                ? new SubjectEnrollmentBlockedByDebtException(studentId, overdue, allowed)
                : new FinalExamRegistrationBlockedByDebtException(studentId, overdue, allowed);
    }
}
