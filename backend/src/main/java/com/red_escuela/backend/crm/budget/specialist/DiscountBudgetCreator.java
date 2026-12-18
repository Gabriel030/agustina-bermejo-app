package com.red_escuela.backend.crm.budget.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetPeriod;
import com.red_escuela.backend.crm.budget.entity.DiscountBudget;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetLimitInvalidException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetPeriodOverlapException;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetRepository;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class DiscountBudgetCreator {

    private final DiscountBudgetRepository budgetRepository;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DiscountBudgetCreator(DiscountBudgetRepository budgetRepository, CurrentPersonService currentPersonService,
                                 AuditTrail auditTrail, Clock clock) {
        this.budgetRepository = budgetRepository;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public Long create(DiscountBudgetCategory category, DiscountBudgetPeriod period, Money limit) {
        if (limit.isNegative() || limit.isZero()) {
            throw new DiscountBudgetLimitInvalidException();
        }
        if (budgetRepository.existsByCategoryAndPeriodYearAndPeriodQuarter(category, period.year(), period.quarter())) {
            throw new DiscountBudgetPeriodOverlapException();
        }
        DiscountBudget budget = DiscountBudget.open(category, period, limit,
                currentPersonService.resolveCurrentPerson().getId(), LocalDateTime.now(clock));
        try {
            budgetRepository.saveAndFlush(budget);
        } catch (DataIntegrityViolationException duplicated) {
            throw new DiscountBudgetPeriodOverlapException();
        }
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_BUDGET_CREATED, AuditEntityType.DISCOUNT_BUDGET,
                budget.getId(), null, budget.auditSnapshot(), null));
        return budget.getId();
    }
}
