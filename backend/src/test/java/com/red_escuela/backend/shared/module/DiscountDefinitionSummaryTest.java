package com.red_escuela.backend.shared.module;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DiscountDefinitionSummaryTest {

    private static final LocalDate WINDOW_FROM = LocalDate.of(2030, 3, 1);
    private static final LocalDate WINDOW_TO = LocalDate.of(2030, 3, 31);

    private static DiscountDefinitionSummary summary(Optional<LocalDate> from, Optional<LocalDate> to) {
        return new DiscountDefinitionSummary(1L, "Promo", DiscountDefinitionKind.COHORT_PROMOTION, false, from, to);
    }

    @Test
    void givenPeriodInsideWindow_whenAsking_thenWindowContainsIt() {
        DiscountDefinitionSummary summary = summary(Optional.of(WINDOW_FROM), Optional.of(WINDOW_TO));

        assertThat(summary.windowContains(WINDOW_FROM, WINDOW_TO)).isTrue();
    }

    @Test
    void givenPeriodStartingBeforeWindow_whenAsking_thenWindowDoesNotContainIt() {
        DiscountDefinitionSummary summary = summary(Optional.of(WINDOW_FROM), Optional.of(WINDOW_TO));

        assertThat(summary.windowContains(WINDOW_FROM.minusDays(1), WINDOW_TO)).isFalse();
    }

    @Test
    void givenPeriodEndingAfterWindow_whenAsking_thenWindowDoesNotContainIt() {
        DiscountDefinitionSummary summary = summary(Optional.of(WINDOW_FROM), Optional.of(WINDOW_TO));

        assertThat(summary.windowContains(WINDOW_FROM, WINDOW_TO.plusDays(1))).isFalse();
    }

    @Test
    void givenOpenEndedWindow_whenAsking_thenOnlyTheStartIsChecked() {
        DiscountDefinitionSummary summary = summary(Optional.of(WINDOW_FROM), Optional.empty());

        assertThat(summary.windowContains(WINDOW_FROM, WINDOW_TO.plusYears(5))).isTrue();
    }

    @Test
    void givenNoWindow_whenAsking_thenAnyPeriodFits() {
        DiscountDefinitionSummary summary = summary(Optional.empty(), Optional.empty());

        assertThat(summary.windowContains(WINDOW_FROM, WINDOW_TO)).isTrue();
    }
}
