package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.shared.domain.Currency;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class CourseEnrollmentBillingTest {

    private static final YearMonth START = YearMonth.of(2031, 3);
    private static final YearMonth END = YearMonth.of(2031, 5);

    private CourseEnrollmentBilling billing(Integer durationMonths, YearMonth start, YearMonth end) {
        return new CourseEnrollmentBilling(1L, 2L, 3L, Currency.ARS, EnrollmentStatus.ENROLLED, durationMonths, start, end, null, null, null);
    }

    @Test
    void termIncludesBothBoundaryMonthsOnly() {
        CourseEnrollmentBilling enrollment = billing(3, START, END);

        assertThat(enrollment.termContains(START.minusMonths(1))).isFalse();
        assertThat(enrollment.termContains(START)).isTrue();
        assertThat(enrollment.termContains(END)).isTrue();
        assertThat(enrollment.termContains(END.plusMonths(1))).isFalse();
    }

    @Test
    void termWithoutADateContainsEveryMonth() {
        assertThat(billing(3, null, END).termContains(END.plusYears(1))).isTrue();
        assertThat(billing(3, START, null).termContains(START.minusYears(1))).isTrue();
    }

    @Test
    void durationLimitsHowManyInvoicesCanBeGenerated() {
        assertThat(billing(2, START, END).canGenerateInvoice(START, 1)).isTrue();
        assertThat(billing(2, START, END).canGenerateInvoice(START, 2)).isFalse();
        assertThat(billing(null, START, END).canGenerateInvoice(START, 99)).isTrue();
        assertThat(billing(2, START, END).canGenerateInvoice(END.plusMonths(1), 0)).isFalse();
    }

    @Test
    void remainingInvoicesDependOnTheDuration() {
        assertThat(billing(3, START, END).remainingInvoices(1)).isEqualTo(2);
        assertThat(billing(null, START, END).remainingInvoices(1)).isNull();
    }
}
