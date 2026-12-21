package com.red_escuela.backend.crm.budget.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetBalance;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.entity.DiscountBudget;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetRepository;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetTotalsQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class DiscountBudgetBalanceFinder {

    private final DiscountBudgetRepository budgetRepository;
    private final DiscountBudgetTotalsQuery totalsQuery;
    private final Clock clock;

    public DiscountBudgetBalanceFinder(DiscountBudgetRepository budgetRepository, DiscountBudgetTotalsQuery totalsQuery, Clock clock) {
        this.budgetRepository = budgetRepository;
        this.totalsQuery = totalsQuery;
        this.clock = clock;
    }

    public Optional<DiscountBudgetBalance> findCurrent(DiscountBudgetCategory category) {
        LocalDate today = LocalDate.now(clock);
        return budgetRepository.findFirstByCategoryAndPeriodStartLessThanEqualAndPeriodEndGreaterThanEqual(category, today, today)
                .map(this::balanceOf);
    }

    private DiscountBudgetBalance balanceOf(DiscountBudget budget) {
        return new DiscountBudgetBalance(budget.getId(), budget.getLimit(),
                totalsQuery.forBudget(budget.getId(), budget.getLimit()).remaining());
    }
}
