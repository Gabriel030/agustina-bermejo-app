package com.red_escuela.backend.shared.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GradeRoundingRuleTest {

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static GradeRoundingRule courseworkRule(GradeRounding mode) {
        return GradeRoundingRule.of(mode, GradeRounding.NONE, 2);
    }

    private static GradeRoundingRule finalRule(GradeRounding mode, int decimals) {
        return GradeRoundingRule.of(GradeRounding.NONE, mode, decimals);
    }

    @Test
    void givenNoRounding_whenAveraging_thenKeepsTwoDecimalsHalfUp() {
        Grade average = courseworkRule(GradeRounding.NONE).courseworkGrade(new BigDecimal("6.505"));

        assertThat(average).isEqualTo(grade("6.51"));
    }

    @Test
    void givenNearestInteger_whenAverageIsSixAndAHalf_thenSeven() {
        Grade average = courseworkRule(GradeRounding.NEAREST_INTEGER).courseworkGrade(new BigDecimal("6.50"));

        assertThat(average).isEqualTo(grade("7"));
    }

    @Test
    void givenNearestInteger_whenAverageIsJustBelowAHalf_thenRoundsDown() {
        Grade average = courseworkRule(GradeRounding.NEAREST_INTEGER).courseworkGrade(new BigDecimal("6.499999"));

        assertThat(average).isEqualTo(grade("6"));
    }

    @Test
    void givenHalfPoint_whenAveragesDiffer_thenSnapsToTheNearestHalf() {
        GradeRoundingRule rule = courseworkRule(GradeRounding.HALF_POINT);

        assertThat(rule.courseworkGrade(new BigDecimal("6.40"))).isEqualTo(grade("6.5"));
        assertThat(rule.courseworkGrade(new BigDecimal("6.75"))).isEqualTo(grade("7"));
        assertThat(rule.courseworkGrade(new BigDecimal("6.24"))).isEqualTo(grade("6"));
    }

    @Test
    void givenUpToInteger_whenAverageHasAnyFraction_thenRoundsUp() {
        GradeRoundingRule rule = courseworkRule(GradeRounding.UP_TO_INTEGER);

        assertThat(rule.courseworkGrade(new BigDecimal("6.01"))).isEqualTo(grade("7"));
        assertThat(rule.courseworkGrade(new BigDecimal("6.00"))).isEqualTo(grade("6"));
    }

    @Test
    void givenUpToInteger_whenAverageIsNine_andNinePointOne_thenNeverExceedsTen() {
        GradeRoundingRule rule = courseworkRule(GradeRounding.UP_TO_INTEGER);

        assertThat(rule.courseworkGrade(new BigDecimal("10.00"))).isEqualTo(grade("10"));
        assertThat(rule.courseworkGrade(new BigDecimal("9.10"))).isEqualTo(grade("10"));
    }

    @Test
    void givenAverageOfGradesWithRounding_whenAveraging_thenUsesTheCourseworkMode() {
        List<Grade> grades = List.of(grade("6"), grade("7"));

        assertThat(Grade.average(grades, courseworkRule(GradeRounding.NEAREST_INTEGER))).contains(grade("7"));
        assertThat(Grade.average(grades, GradeRoundingRule.UNROUNDED)).contains(grade("6.5"));
        assertThat(Grade.average(grades)).contains(grade("6.5"));
    }

    @Test
    void givenFinalWithOneDecimal_whenTribunalEntersSevenTwentyFive_thenStoresSevenThree() {
        Grade stored = finalRule(GradeRounding.NONE, 1).finalGrade(grade("7.25"));

        assertThat(stored).isEqualTo(grade("7.3"));
    }

    @Test
    void givenFinalWithZeroDecimals_whenTribunalEntersSixAndAHalf_thenStoresSeven() {
        Grade stored = finalRule(GradeRounding.NONE, 0).finalGrade(grade("6.5"));

        assertThat(stored).isEqualTo(grade("7"));
    }

    @Test
    void givenFinalHalfPoint_whenTribunalEntersSixTwentyFour_thenStoresSix() {
        Grade stored = finalRule(GradeRounding.HALF_POINT, 2).finalGrade(grade("6.24"));

        assertThat(stored).isEqualTo(grade("6"));
    }

    @Test
    void givenDifferentModes_whenRoundingEachGrade_thenEachUsesItsOwn() {
        GradeRoundingRule rule = GradeRoundingRule.of(GradeRounding.NEAREST_INTEGER, GradeRounding.NONE, 2);

        assertThat(rule.courseworkGrade(new BigDecimal("6.50"))).isEqualTo(grade("7"));
        assertThat(rule.finalGrade(grade("6.50"))).isEqualTo(grade("6.5"));
    }

    @Test
    void givenMoreThanTwoFinalDecimals_whenBuildingTheRule_thenRejected() {
        assertThatThrownBy(() -> GradeRoundingRule.of(GradeRounding.NONE, GradeRounding.NONE, 3))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
