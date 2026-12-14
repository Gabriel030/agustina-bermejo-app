package com.red_escuela.backend.crm.budget.repository;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@Transactional(readOnly = true)
public class DiscountBudgetTotalsQuery {

    private static final String SELECT_LIST = """
            coalesce(sum(case when not e.is_exception then case e.type when 'RESERVATION' then e.amount else -e.amount end else 0 end), 0) as reserved,
            coalesce(sum(case when not e.is_exception and e.type = 'CONSUMPTION' then e.amount else 0 end), 0) as consumed,
            coalesce(sum(case when e.is_exception then case e.type when 'RESERVATION' then e.amount when 'RELEASE' then -e.amount else 0 end else 0 end), 0) as exceeded,
            coalesce(sum(case when e.is_exception then case e.type when 'RESERVATION' then e.amount else -e.amount end else 0 end), 0) as exception_held
            """;

    public static final String AGGREGATES = "(select e.budget_id, " + SELECT_LIST
            + " from discount_budget_entry e group by e.budget_id)";

    private final NamedParameterJdbcTemplate jdbc;

    public DiscountBudgetTotalsQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public DiscountBudgetTotals forBudget(Long budgetId, Money limit) {
        return jdbc.queryForObject("select " + SELECT_LIST + " from discount_budget_entry e where e.budget_id = :id",
                new MapSqlParameterSource("id", budgetId),
                (rs, index) -> totals(limit, rs.getBigDecimal("reserved"), rs.getBigDecimal("consumed"),
                        rs.getBigDecimal("exceeded"), rs.getBigDecimal("exception_held")));
    }

    public static DiscountBudgetTotals totals(Money limit, BigDecimal reserved, BigDecimal consumed, BigDecimal exceeded,
                                              BigDecimal exceptionHeld) {
        return new DiscountBudgetTotals(limit, Money.of(reserved, limit.currency()), Money.of(consumed, limit.currency()),
                Money.of(exceeded, limit.currency()), Money.of(exceptionHeld, limit.currency()));
    }
}
