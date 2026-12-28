package com.red_escuela.backend.billing.discount.domain;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-577")
@Tag("D-576")
class EarlyPaymentDeadlineTest {

    private static final YearMonth MARCH = YearMonth.of(2027, 3);

    @Test
    void whenPaidOnTheLimitDay_thenTheDeadlineIsMet() {
        assertThat(EarlyPaymentDeadline.isMetBy(LocalDate.of(2027, 3, 10), MARCH, 10)).isTrue();
    }

    @Test
    void whenPaidTheDayAfterTheLimitDay_thenTheDeadlineIsMissed() {
        assertThat(EarlyPaymentDeadline.isMetBy(LocalDate.of(2027, 3, 11), MARCH, 10)).isFalse();
    }

    @Test
    void whenPaidInAnEarlierMonthThanThePeriod_thenTheDeadlineIsMet() {
        assertThat(EarlyPaymentDeadline.isMetBy(LocalDate.of(2027, 2, 27), MARCH, 5)).isTrue();
    }

    @Test
    void whenPaidInALaterMonthThanThePeriod_thenTheDeadlineIsMissed() {
        assertThat(EarlyPaymentDeadline.isMetBy(LocalDate.of(2027, 4, 1), MARCH, 28)).isFalse();
    }

    @Test
    void whenPaidOnTheDueDate_thenTheInstallmentIsNotOverdue() {
        assertThat(EarlyPaymentDeadline.isPastDueDate(LocalDate.of(2027, 3, 20), LocalDate.of(2027, 3, 20))).isFalse();
    }

    @Test
    void whenPaidTheDayAfterTheDueDate_thenTheInstallmentIsOverdue() {
        assertThat(EarlyPaymentDeadline.isPastDueDate(LocalDate.of(2027, 3, 21), LocalDate.of(2027, 3, 20))).isTrue();
    }
}
