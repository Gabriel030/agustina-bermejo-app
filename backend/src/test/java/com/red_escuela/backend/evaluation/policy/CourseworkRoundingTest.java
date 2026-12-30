package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.GradeRounding;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CourseworkRoundingTest {

    private final CourseworkOutcomeCalculator calculator = new CourseworkOutcomeCalculator();

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static GradeItem item(GradeItemType type, int sequence, String score) {
        GradeItem item = new GradeItem();
        item.setType(type);
        item.setSequenceNumber(sequence);
        item.setScore(grade(score));
        item.setWeight(1.0);
        return item;
    }

    private static EvaluationScheme schemeWithoutFinal() {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setExamCountExpected(2);
        scheme.setTpCountExpected(1);
        scheme.setHasFinal(false);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(grade("4"));
        scheme.setMinApprovalGrade(grade("7"));
        return scheme;
    }

    private Optional<CourseworkOutcome> outcomeOf(GradeRoundingRule rounding) {
        List<GradeItem> items = List.of(item(GradeItemType.EXAM, 1, "7"), item(GradeItemType.EXAM, 2, "7"),
                item(GradeItemType.TP, 1, "6"));
        return calculator.calculate(schemeWithoutFinal(), 1, items, EnrollmentStatus.IN_PROGRESS, 1, rounding);
    }

    @Test
    void givenNoRounding_whenAverageIsSixPointSixSeven_thenFailsTheMinimumOfSeven() {
        Optional<CourseworkOutcome> outcome = outcomeOf(GradeRoundingRule.UNROUNDED);

        assertThat(outcome).hasValueSatisfying(result -> assertThat(result.status()).isEqualTo(EnrollmentStatus.FAILED));
    }

    @Test
    void givenNearestInteger_whenAverageIsSixPointSixSeven_thenApprovesWithSeven() {
        GradeRoundingRule rounding = GradeRoundingRule.of(GradeRounding.NEAREST_INTEGER, GradeRounding.NONE, 2);

        Optional<CourseworkOutcome> outcome = outcomeOf(rounding);

        assertThat(outcome).contains(new CourseworkOutcome(EnrollmentStatus.APPROVED, grade("7"), FinalGradeType.PROMOTION));
    }

    @Test
    void givenFinalRoundingOnly_whenCourseworkIsAveraged_thenTheFinalModeDoesNotApply() {
        GradeRoundingRule rounding = GradeRoundingRule.of(GradeRounding.NONE, GradeRounding.NEAREST_INTEGER, 0);

        Optional<CourseworkOutcome> outcome = outcomeOf(rounding);

        assertThat(outcome).hasValueSatisfying(result -> assertThat(result.status()).isEqualTo(EnrollmentStatus.FAILED));
    }

    @Test
    void givenWeightedAverage_whenAverageIsSixAndAHalfAndRoundsToSeven_thenAggregateMeetsTheMinimum() {
        List<GradeItem> items = List.of(item(GradeItemType.EXAM, 1, "6"), item(GradeItemType.EXAM, 2, "7"));
        GradeRoundingRule rounding = GradeRoundingRule.of(GradeRounding.NEAREST_INTEGER, GradeRounding.NONE, 2);

        Grade rounded = CourseworkGrades.aggregate(GradeAggregationMethod.WEIGHTED_AVERAGE, items, rounding).orElseThrow();
        Grade unrounded = CourseworkGrades.aggregate(GradeAggregationMethod.WEIGHTED_AVERAGE, items, GradeRoundingRule.UNROUNDED).orElseThrow();

        assertThat(rounded).isEqualTo(grade("7"));
        assertThat(unrounded).isEqualTo(grade("6.5"));
    }
}
