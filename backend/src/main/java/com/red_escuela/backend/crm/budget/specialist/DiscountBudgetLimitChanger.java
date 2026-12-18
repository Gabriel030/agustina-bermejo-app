package com.red_escuela.backend.crm.budget.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.crm.budget.entity.DiscountBudget;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetCurrencyMismatchException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetLimitBelowCommittedException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetLimitInvalidException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetNotFoundException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetStaleException;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetRepository;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetTotalsQuery;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class DiscountBudgetLimitChanger {

    private final DiscountBudgetRepository budgetRepository;
    private final DiscountBudgetTotalsQuery totalsQuery;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DiscountBudgetLimitChanger(DiscountBudgetRepository budgetRepository, DiscountBudgetTotalsQuery totalsQuery,
                                      AuditTrail auditTrail, Clock clock) {
        this.budgetRepository = budgetRepository;
        this.totalsQuery = totalsQuery;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void change(Long budgetId, Money newLimit, long version) {
        DiscountBudget budget = budgetRepository.findLockedById(budgetId)
                .orElseThrow(() -> new DiscountBudgetNotFoundException(budgetId));
        if (!budget.hasVersion(version)) {
            throw new DiscountBudgetStaleException(budgetId);
        }
        if (newLimit.currency() != budget.getLimit().currency()) {
            throw new DiscountBudgetCurrencyMismatchException();
        }
        if (newLimit.isNegative() || newLimit.isZero()) {
            throw new DiscountBudgetLimitInvalidException();
        }
        DiscountBudgetTotals totals = totalsQuery.forBudget(budgetId, budget.getLimit());
        if (newLimit.minus(totals.committed()).isNegative()) {
            throw new DiscountBudgetLimitBelowCommittedException();
        }
        String before = budget.auditSnapshot();
        budget.changeLimit(newLimit, LocalDateTime.now(clock));
        budgetRepository.saveAndFlush(budget);
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_BUDGET_LIMIT_CHANGED, AuditEntityType.DISCOUNT_BUDGET,
                budgetId, before, budget.auditSnapshot(), null));
    }
}
