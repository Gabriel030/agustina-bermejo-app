package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class DemoAcademicProfileTest {
    private static final BigDecimal MIN_REGULAR_GRADE = BigDecimal.valueOf(4);

    @Test
    void failingProfileCannotTakeExamsWhenCourseworkIsBelowTheMinimum() {
        assertThat(DemoAcademicProfile.FAILING.mayTakeExams(2, MIN_REGULAR_GRADE)).isFalse();
        assertThat(DemoAcademicProfile.FAILING.expectedExamScores(2, 2, MIN_REGULAR_GRADE)).isEmpty();
    }

    @Test
    void excellentProfileTakesExamsWhenCourseworkIsPassed() {
        assertThat(DemoAcademicProfile.EXCELLENT.mayTakeExams(2, MIN_REGULAR_GRADE)).isTrue();
        assertThat(DemoAcademicProfile.EXCELLENT.expectedExamScores(2, 2, MIN_REGULAR_GRADE))
                .containsExactly(BigDecimal.valueOf(8), BigDecimal.valueOf(9));
    }

    @Test
    void anyProfileTakesExamsWhenThereIsNoCoursework() {
        assertThat(DemoAcademicProfile.FAILING.mayTakeExams(0, MIN_REGULAR_GRADE)).isTrue();
        assertThat(DemoAcademicProfile.FAILING.expectedExamScores(2, 0, MIN_REGULAR_GRADE)).hasSize(2);
    }
}
