package com.red_escuela.backend.crm.budget.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.crm.budget.domain.DiscountRates;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.AppliedDiscountSummary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DiscountBudgetResponseTest {

    private static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private static DiscountBudgetResponse responseFor(DiscountBudgetLine line, AppliedDiscountSummary summary) {
        DiscountBudgetTotals totals = new DiscountBudgetTotals(ars("1000.00"), ars("0.00"), ars("18.00"), ars("0.00"), ars("0.00"));
        return DiscountBudgetResponse.of(1L, line, 2027, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31), totals, 0L, 1L, "Director",
                LocalDateTime.of(2027, 1, 1, 0, 0), new DiscountRates(summary));
    }

    @Test
    void exposesTheTotalRateAndTheRateOfItsOwnLineNextToTheConsumed() {
        AppliedDiscountSummary summary = new AppliedDiscountSummary(ars("100.00"), ars("8.00"), ars("3.00"), ars("2.00"), ars("5.00"));

        DiscountBudgetResponse response = responseFor(DiscountBudgetLine.SCHOLARSHIPS, summary);

        assertThat(response.totalDiscountRate().points()).isEqualByComparingTo("18.00");
        assertThat(response.discountRate().points()).isEqualByComparingTo("8.00");
        assertThat(response.consumed()).isEqualTo(ars("18.00"));
    }

    @Test
    void leavesBothRatesEmptyWhenThereAreNoInstallments() {
        AppliedDiscountSummary summary = new AppliedDiscountSummary(ars("0.00"), ars("0.00"), ars("0.00"), ars("0.00"), ars("0.00"));

        DiscountBudgetResponse response = responseFor(DiscountBudgetLine.CAMPAIGNS, summary);

        assertThat(response.discountRate()).isNull();
        assertThat(response.totalDiscountRate()).isNull();
    }
}
