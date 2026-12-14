package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockRule;
import com.red_escuela.backend.billing.debtblock.exception.FinalExamRegistrationBlockedByDebtException;
import com.red_escuela.backend.billing.debtblock.exception.SubjectEnrollmentBlockedByDebtException;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockRuleRepository;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DebtBlockContext;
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

    private void verifyAllowedInTermWhilePaying(Long studentId, DebtBlockContext context, DebtBlockOverride override, Long termId, Collection<Long> invoiceIdsBeingPaid) {
        if (billingMode.currentMode() != BillingMode.FULL || override.mode() == DebtBlockMode.NEVER) {
            return;
        }
        DebtBlockRule rule = ruleRepository.findById(context).orElse(null);
        OptionalInt allowed = allowedOverdueDocuments(rule, override);
        if (allowed.isEmpty() || exceptionRepository.existsInEffect(studentId, context, termId, LocalDateTime.now(clock))) {
            return;
        }
        int overdue = overdueDebtFinder.countOverdueDocumentsCountingPendingReceipts(studentId, LocalDate.now(clock),
                rule == null ? Set.of() : rule.countedTypeNames(), Set.copyOf(invoiceIdsBeingPaid));
        if (overdue > allowed.getAsInt()) {
            throw blockedBy(context, studentId, overdue, allowed.getAsInt());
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
