package com.red_escuela.backend.enrollment.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class CohortStartPolicyTest {

    private final CohortStartPolicy policy = new CohortStartPolicy();

    @Test
    void cohortCursadaStartWinsOverTheEntryYear() {
        assertThat(policy.cohortStartOf(LocalDate.of(2023, 8, 1), 2022)).contains(LocalDate.of(2023, 8, 1));
    }

    @Test
    void withoutCohortTheFirstOfMarchOfTheEntryYearIsUsed() {
        assertThat(policy.cohortStartOf(null, 2022)).contains(LocalDate.of(2022, 3, 1));
    }

    @Test
    void withoutCohortNorEntryYearThereIsNoStart() {
        assertThat(policy.cohortStartOf(null, null)).isEmpty();
    }
}
