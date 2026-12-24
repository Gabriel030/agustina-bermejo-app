package com.red_escuela.backend.crm.offer.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class InstallmentsInYearTest {

    @Test
    void coveredInstallmentsFittingInTheYearAreAllCounted() {
        assertThat(InstallmentsInYear.of(4, LocalDate.of(2027, 5, 10))).isEqualTo(4);
    }

    @Test
    void installmentsBeyondDecemberAreLeftForTheNextYear() {
        assertThat(InstallmentsInYear.of(4, LocalDate.of(2027, 11, 10))).isEqualTo(2);
    }

    @Test
    void theMonthOfDecemberCountsOneInstallment() {
        assertThat(InstallmentsInYear.of(10, LocalDate.of(2027, 12, 31))).isEqualTo(1);
    }

    @Test
    void theWholeYearIsCountedFromJanuary() {
        assertThat(InstallmentsInYear.of(20, LocalDate.of(2028, 1, 1))).isEqualTo(12);
    }
}
