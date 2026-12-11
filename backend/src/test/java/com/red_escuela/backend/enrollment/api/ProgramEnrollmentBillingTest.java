package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.shared.domain.Currency;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class ProgramEnrollmentBillingTest {

    private static ProgramEnrollmentBilling enrollment(ProgramEnrollmentStatus status, LocalDateTime enrollmentDate, Long cohortId, LocalDate cursadaStart) {
        return new ProgramEnrollmentBilling(1L, 2L, 3L, Currency.ARS, status, enrollmentDate, null, cohortId, cohortId == null ? null : 9L, cursadaStart);
    }

    @Test
    void entryMonthIsTheCohortCursadaStartWhenTheEnrollmentHasACohort() {
        ProgramEnrollmentBilling enrollment = enrollment(ProgramEnrollmentStatus.ENROLLED, LocalDateTime.of(2026, 4, 20, 10, 0), 5L, LocalDate.of(2026, 3, 1));

        assertThat(enrollment.entryMonth()).isEqualTo(YearMonth.of(2026, 3));
    }

    @Test
    void entryMonthIsTheEnrollmentDateMonthWithoutCohort() {
        ProgramEnrollmentBilling enrollment = enrollment(ProgramEnrollmentStatus.ENROLLED, LocalDateTime.of(2026, 4, 20, 10, 0), null, null);

        assertThat(enrollment.entryMonth()).isEqualTo(YearMonth.of(2026, 4));
    }

    @Test
    void entryMonthIsNullWithoutCohortNorEnrollmentDate() {
        assertThat(enrollment(ProgramEnrollmentStatus.ENROLLED, null, null, null).entryMonth()).isNull();
    }

    @Test
    void onlyEnrolledAndPausedEnrollmentsAreActive() {
        for (ProgramEnrollmentStatus status : ProgramEnrollmentStatus.values()) {
            boolean expected = status == ProgramEnrollmentStatus.ENROLLED || status == ProgramEnrollmentStatus.PAUSED;
            assertThat(enrollment(status, null, null, null).isActive()).as(status.name()).isEqualTo(expected);
        }
    }

    @Test
    void onlyPausedIsPaused() {
        for (ProgramEnrollmentStatus status : ProgramEnrollmentStatus.values()) {
            assertThat(enrollment(status, null, null, null).isPaused()).as(status.name()).isEqualTo(status == ProgramEnrollmentStatus.PAUSED);
        }
    }
}
