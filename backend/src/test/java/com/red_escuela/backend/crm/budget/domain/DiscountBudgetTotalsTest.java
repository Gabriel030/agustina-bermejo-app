package com.red_escuela.backend.crm.budget.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DiscountBudgetTotalsTest {

    private static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private static DiscountBudgetTotals totals(String reserved, String consumed, String exceeded) {
        return new DiscountBudgetTotals(ars("1000.00"), ars(reserved), ars(consumed), ars(exceeded), ars(exceeded));
    }

    @Test
    void usageBelowEightyPercentIsNormal() {
        assertThat(totals("799.99", "0.00", "0.00").usageLevel()).isEqualTo(DiscountBudgetUsageLevel.NORMAL);
    }

    @Test
    void emptyBudgetIsNormal() {
        assertThat(totals("0.00", "0.00", "0.00").usageLevel()).isEqualTo(DiscountBudgetUsageLevel.NORMAL);
    }

    @Test
    void usageExactlyAtEightyPercentIsWarning() {
        assertThat(totals("500.00", "300.00", "0.00").usageLevel()).isEqualTo(DiscountBudgetUsageLevel.WARNING);
    }

    @Test
    void usageJustBelowTheLimitIsWarning() {
        assertThat(totals("999.99", "0.00", "0.00").usageLevel()).isEqualTo(DiscountBudgetUsageLevel.WARNING);
    }

    @Test
    void usageExactlyAtTheLimitIsCeilingReached() {
        assertThat(totals("400.00", "600.00", "0.00").usageLevel()).isEqualTo(DiscountBudgetUsageLevel.CEILING_REACHED);
    }

    @Test
    void anApprovedExceptionKeepsTheCeilingReached() {
        assertThat(totals("950.00", "0.00", "200.00").usageLevel()).isEqualTo(DiscountBudgetUsageLevel.CEILING_REACHED);
    }
}
