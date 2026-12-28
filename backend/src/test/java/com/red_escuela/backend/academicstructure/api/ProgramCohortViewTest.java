package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ProgramCohortViewTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 10);
    private static final LocalDate END = LocalDate.of(2027, 2, 1);

    @Test
    void openedCohortAcceptsAdmissionsOnBothWindowEdgesOnly() {
        ProgramCohortView cohort = cohort(LocalDateTime.of(2027, 1, 1, 8, 0));

        assertThat(cohort.isAdmissionOpenOn(START.minusDays(1))).isFalse();
        assertThat(cohort.isAdmissionOpenOn(START)).isTrue();
        assertThat(cohort.isAdmissionOpenOn(END)).isTrue();
        assertThat(cohort.isAdmissionOpenOn(END.plusDays(1))).isFalse();
    }

    @Test
    void unopenedCohortNeverAcceptsAdmissions() {
        assertThat(cohort(null).isAdmissionOpenOn(START)).isFalse();
    }

    @Test
    void deactivatedCohortNeverAcceptsAdmissions() {
        LocalDateTime openedAt = LocalDateTime.of(2027, 1, 1, 8, 0);
        ProgramCohortView cohort = new ProgramCohortView(1L, "2027-1C", 2L, 3L, 4L, 5L, "Plan", CohortIntake.FIRST, START, END, START,
                openedAt, openedAt, 6L, openedAt.plusDays(1));

        assertThat(cohort.isAdmissionOpenOn(START)).isFalse();
    }

    private ProgramCohortView cohort(LocalDateTime openedAt) {
        return new ProgramCohortView(1L, "2027-1C", 2L, 3L, 4L, 5L, "Plan", CohortIntake.FIRST, START, END, START, openedAt, openedAt, 6L, null);
    }
}
