package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-577")
class EarlyPaymentSimulationTest {
    private static final YearMonth APRIL = YearMonth.of(2031, 4);
    private static final LocalDate DUE_DATE = LocalDate.of(2031, 4, 20);

    private static NonNegativeMoney ars(String amount) {
        return NonNegativeMoney.of(new BigDecimal(amount), Currency.ARS);
    }

    private static DiscountDefinition rule(String points, int limitDay) {
        DiscountDefinitionDraft draft = DiscountDraftBuilder.earlyPayment().withPercent(points).withEarlyPaymentLimitDay(limitDay)
                .availableFrom(LocalDate.of(2031, 1, 1)).build();
        return DiscountDefinition.publishDiscountDefinition(draft, 1L, Instant.parse("2031-01-01T00:00:00Z"));
    }

    private static Optional<EarlyPaymentSimulation> evaluate(List<DiscountDefinition> rules, boolean upfront, LocalDate paymentDate, String appliedDiscount) {
        return EarlyPaymentSimulation.evaluate(rules, new EarlyPaymentSimulation.Charge(APRIL, DUE_DATE, upfront, ars("50000.00"), ars(appliedDiscount)), paymentDate);
    }

    @Test
    void givenNoActiveRule_whenEvaluating_thenThereIsNoSimulation() {
        assertThat(evaluate(List.of(), false, LocalDate.of(2031, 4, 5), "0.00")).isEmpty();
    }

    @Test
    void givenPaymentOnTheLimitDay_whenEvaluating_thenTheEarlyPaymentAppliesWithItsCredit() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 10)), false, LocalDate.of(2031, 4, 10), "0.00");

        assertThat(simulation).get().satisfies(found -> {
            assertThat(found.applies()).isTrue();
            assertThat(found.discardCode()).isNull();
            assertThat(found.limitDay()).isEqualTo(10);
            assertThat(found.saving()).isEqualTo(ars("5000.00"));
            assertThat(found.credit()).isEqualTo(ars("5000.00"));
        });
    }

    @Test
    void givenPaymentTheDayAfterTheLimitDay_whenEvaluating_thenItIsDiscardedAfterLimitDay() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 10)), false, LocalDate.of(2031, 4, 11), "0.00");

        assertThat(simulation).get().satisfies(found -> {
            assertThat(found.applies()).isFalse();
            assertThat(found.discardCode()).isEqualTo("EARLY_PAYMENT_AFTER_LIMIT_DAY");
            assertThat(found.credit()).isEqualTo(ars("0.00"));
        });
    }

    @Test
    void givenTwoRulesAndPaymentAfterBothLimitDays_whenEvaluating_thenTheDiscardReportsTheLatestLimitDay() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 5), rule("10", 10)), false, LocalDate.of(2031, 4, 12), "0.00");

        assertThat(simulation).get().satisfies(found -> {
            assertThat(found.discardCode()).isEqualTo("EARLY_PAYMENT_AFTER_LIMIT_DAY");
            assertThat(found.limitDay()).isEqualTo(10);
        });
    }

    @Test
    void givenPaymentAfterTheDueDate_whenEvaluating_thenItIsDiscardedAsOverdue() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 28)), false, LocalDate.of(2031, 4, 21), "0.00");

        assertThat(simulation).get().extracting(EarlyPaymentSimulation::discardCode).isEqualTo("EARLY_PAYMENT_INSTALLMENT_OVERDUE");
    }

    @Test
    void givenAnAnnualUpfrontCharge_whenEvaluating_thenItIsDiscardedAsNotEligible() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 10)), true, LocalDate.of(2031, 4, 5), "0.00");

        assertThat(simulation).get().extracting(EarlyPaymentSimulation::discardCode).isEqualTo("EARLY_PAYMENT_ANNUAL_NOT_ELIGIBLE");
    }

    @Test
    void givenAnAppliedDiscountThatSavesMore_whenEvaluating_thenItIsDiscardedAsNotBetter() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 10)), false, LocalDate.of(2031, 4, 5), "7000.00");

        assertThat(simulation).get().satisfies(found -> {
            assertThat(found.applies()).isFalse();
            assertThat(found.discardCode()).isEqualTo("EARLY_PAYMENT_NOT_BETTER_THAN_APPLIED");
        });
    }

    @Test
    void givenAnAppliedDiscountThatSavesLess_whenEvaluating_thenTheCreditIsOnlyTheDifference() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 10)), false, LocalDate.of(2031, 4, 5), "2000.00");

        assertThat(simulation).get().satisfies(found -> {
            assertThat(found.applies()).isTrue();
            assertThat(found.appliedDiscount()).isEqualTo(ars("2000.00"));
            assertThat(found.credit()).isEqualTo(ars("3000.00"));
        });
    }

    @Test
    void givenAnAppliedDiscountThatSavesTheSame_whenEvaluating_thenItIsDiscardedAsNotBetter() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("10", 10)), false, LocalDate.of(2031, 4, 5), "5000.00");

        assertThat(simulation).get().extracting(EarlyPaymentSimulation::discardCode).isEqualTo("EARLY_PAYMENT_NOT_BETTER_THAN_APPLIED");
    }

    @Test
    void givenTwoRules_whenEvaluating_thenTheOneWithTheBiggerCreditWins() {
        Optional<EarlyPaymentSimulation> simulation = evaluate(List.of(rule("5", 10), rule("12", 10)), false, LocalDate.of(2031, 4, 5), "0.00");

        assertThat(simulation).get().extracting(EarlyPaymentSimulation::credit).isEqualTo(ars("6000.00"));
    }
}
