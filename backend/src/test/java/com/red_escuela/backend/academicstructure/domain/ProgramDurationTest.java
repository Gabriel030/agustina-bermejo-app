package com.red_escuela.backend.academicstructure.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProgramDurationTest {

    @ParameterizedTest
    @CsvSource({
            "30, 2020-03-01, 2022-08-31",
            "36, 2020-03-01, 2023-02-28",
            "24, 2022-03-01, 2024-02-29",
            "30, 2020-08-01, 2023-01-31"
    })
    void expectedGraduationIsStartPlusDurationMinusOneDay(int months, LocalDate start, LocalDate expected) {
        assertThat(ProgramDuration.expectedGraduationOn(start, months)).contains(expected);
    }

    @Test
    void expectedGraduationIsUnknownWithoutStartOrDuration() {
        assertThat(ProgramDuration.expectedGraduationOn(null, 30)).isEmpty();
        assertThat(ProgramDuration.expectedGraduationOn(LocalDate.of(2020, 3, 1), null)).isEmpty();
    }

    @Test
    void monthsAreKeptWhileTheyStillSpanTheSameYears() {
        assertThat(ProgramDuration.monthsFor(3, 30)).isEqualTo(30);
    }

    @Test
    void monthsFollowTheYearsWhenTheyStopMatching() {
        assertThat(ProgramDuration.monthsFor(4, 30)).isEqualTo(48);
        assertThat(ProgramDuration.monthsFor(3, null)).isEqualTo(36);
        assertThat(ProgramDuration.monthsFor(null, null)).isNull();
    }
}
