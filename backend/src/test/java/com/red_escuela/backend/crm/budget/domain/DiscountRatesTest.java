package com.red_escuela.backend.crm.budget.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.AppliedDiscountSummary;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DiscountRatesTest {

    private static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private static DiscountRates rates(String gross, String scholarships, String campaigns, String individual,
                                       String automatic) {
        return new DiscountRates(new AppliedDiscountSummary(ars(gross), ars(scholarships), ars(campaigns),
                ars(individual), ars(automatic)));
    }

    @Test
    void totalRateIncludesAutomaticDiscountsOverTheGrossInstallments() {
        DiscountRates rates = rates("100.00", "6.00", "4.00", "3.00", "5.00");

        assertThat(rates.total().orElseThrow().points()).isEqualByComparingTo("18.00");
    }

    @Test
    void lineRateExcludesAutomaticDiscountsAndOtherLines() {
        DiscountRates rates = rates("100.00", "6.00", "4.00", "3.00", "5.00");

        assertThat(rates.forLine(DiscountBudgetLine.SCHOLARSHIPS).orElseThrow().points()).isEqualByComparingTo("6.00");
        assertThat(rates.forLine(DiscountBudgetLine.CAMPAIGNS).orElseThrow().points()).isEqualByComparingTo("4.00");
        assertThat(rates.forLine(DiscountBudgetLine.INDIVIDUAL_OFFERS).orElseThrow().points()).isEqualByComparingTo("3.00");
    }

    @Test
    void rateIsEmptyWhenThereAreNoGrossInstallments() {
        DiscountRates rates = rates("0.00", "0.00", "0.00", "0.00", "0.00");

        assertThat(rates.total()).isEmpty();
        assertThat(rates.forLine(DiscountBudgetLine.CAMPAIGNS)).isEmpty();
    }

    @Test
    void rateIsZeroWhenThereAreInstallmentsWithoutDiscounts() {
        DiscountRates rates = rates("100.00", "0.00", "0.00", "0.00", "0.00");

        assertThat(rates.total().orElseThrow().points()).isEqualByComparingTo("0.00");
    }
}
