package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockRule;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockRuleRepository;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class StudentDebtBlockFinder {

    private final CurrentBillingModePort billingMode;
    private final DebtBlockRuleRepository ruleRepository;
    private final DebtBlockExceptionRepository exceptionRepository;
    private final StudentOverdueDebtFinder overdueDebtFinder;
    private final Clock clock;

    public StudentDebtBlockFinder(CurrentBillingModePort billingMode, DebtBlockRuleRepository ruleRepository, DebtBlockExceptionRepository exceptionRepository,
                                  StudentOverdueDebtFinder overdueDebtFinder, Clock clock) {
        this.billingMode = billingMode;
        this.ruleRepository = ruleRepository;
        this.exceptionRepository = exceptionRepository;
        this.overdueDebtFinder = overdueDebtFinder;
        this.clock = clock;
    }

    public Set<Long> findBlockedStudentIds(Collection<Long> candidateStudentIds) {
        if (candidateStudentIds.isEmpty() || billingMode.currentMode() != BillingMode.FULL) {
            return Set.of();
        }
        Set<Long> blocked = new HashSet<>();
        for (DebtBlockContext context : DebtBlockContext.values()) {
            blocked.addAll(findBlockedStudentIdsIn(context, candidateStudentIds));
        }
        return blocked;
    }

    public boolean isStudentBlockedIn(Long studentId, DebtBlockContext context) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return false;
        }
        return findBlockedStudentIdsIn(context, Set.of(studentId)).contains(studentId);
    }

    private Set<Long> findBlockedStudentIdsIn(DebtBlockContext context, Collection<Long> candidateStudentIds) {
        DebtBlockRule rule = ruleRepository.findById(context).orElse(null);
        if (rule != null && !rule.isBlocks()) {
            return Set.of();
        }
        int allowed = rule == null ? 0 : rule.getMaxOverdueDocuments();
        Set<String> countedTypes = rule == null ? Set.of() : rule.countedTypeNames();
        Map<Long, Integer> overdueByStudent = overdueDebtFinder.countOverdueDocumentsCountingPendingReceiptsByStudent(candidateStudentIds,
                LocalDate.now(clock), countedTypes);
        Set<Long> overAllowance = new HashSet<>();
        overdueByStudent.forEach((studentId, overdue) -> {
            if (overdue > allowed) {
                overAllowance.add(studentId);
            }
        });
        if (overAllowance.isEmpty()) {
            return Set.of();
        }
        overAllowance.removeAll(exceptionRepository.findStudentIdsWithExceptionInEffect(overAllowance, context, LocalDateTime.now(clock)));
        return overAllowance;
    }
}
