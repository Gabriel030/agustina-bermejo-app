package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttendanceRuleSetEvaluatorTest {

    private final AttendanceRuleSetEvaluator evaluator = new AttendanceRuleSetEvaluator();

    private static Percentage points(String value) {
        return Percentage.ofPoints(new BigDecimal(value));
    }

    private static AttendanceSheet sheet(String absencePoints, boolean reinstated) {
        return new AttendanceSheet(points(absencePoints), reinstated);
    }

    private static AttendanceRule absenceRule(String name, ComparisonOperator operator, String threshold, RuleOutcome outcome) {
        AttendanceCondition condition = new AttendanceCondition(Connector.AND, RuleInstanceKind.ABSENCE_TOTAL, operator, points(threshold));
        return new AttendanceRule(name, List.of(condition), outcome);
    }

    private static AttendanceRule otherwise(RuleOutcome outcome) {
        return new AttendanceRule("En cualquier otro caso", List.of(), outcome);
    }

    @Test
    void givenAbsenceEqualToTheLimit_whenEvaluatedWithTheTemplate_thenIsRegularBecauseTheComparisonIsStrict() {
        AttendanceEvaluation evaluation = evaluator.evaluate(DefaultAttendanceRuleSet.of(points("25")), sheet("25", false));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.REGULAR);
    }

    @Test
    void givenAbsenceJustAboveTheLimit_whenEvaluatedWithTheTemplate_thenIsFree() {
        AttendanceEvaluation evaluation = evaluator.evaluate(DefaultAttendanceRuleSet.of(points("25")), sheet("25.01", false));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.FREE);
        assertThat(evaluation.appliedRule().name()).isEqualTo("Supera el máximo de inasistencias");
    }

    @Test
    void givenNoAbsences_whenEvaluatedWithAZeroLimit_thenIsRegular() {
        AttendanceEvaluation evaluation = evaluator.evaluate(DefaultAttendanceRuleSet.of(points("0")), sheet("0", false));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.REGULAR);
    }

    @Test
    void givenAbsenceAboveTheLimitButReinstated_whenEvaluatedWithTheTemplate_thenFallsToRegular() {
        AttendanceEvaluation evaluation = evaluator.evaluate(DefaultAttendanceRuleSet.of(points("25")), sheet("60", true));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.REGULAR);
        assertThat(evaluation.appliedRule().name()).isEqualTo("Regular");
    }

    @Test
    void givenSeveralTiers_whenEvaluated_thenTheFirstMatchingRuleInOrderWins() {
        AttendanceRuleSet ruleSet = new AttendanceRuleSet(List.of(
                absenceRule("Libre", ComparisonOperator.GREATER, "30", RuleOutcome.FREE),
                absenceRule("Rinde examen", ComparisonOperator.GREATER, "20", RuleOutcome.RETAKES),
                otherwise(RuleOutcome.REGULAR)));

        assertThat(evaluator.evaluate(ruleSet, sheet("35", false)).outcome()).isEqualTo(RuleOutcome.FREE);
        assertThat(evaluator.evaluate(ruleSet, sheet("25", false)).outcome()).isEqualTo(RuleOutcome.RETAKES);
        assertThat(evaluator.evaluate(ruleSet, sheet("20", false)).outcome()).isEqualTo(RuleOutcome.REGULAR);
    }

    @Test
    void givenTwoConditionsWithOr_whenEitherHolds_thenTheRuleApplies() {
        AttendanceCondition high = new AttendanceCondition(Connector.AND, RuleInstanceKind.ABSENCE_TOTAL, ComparisonOperator.GREATER, points("40"));
        AttendanceCondition equalToTen = new AttendanceCondition(Connector.OR, RuleInstanceKind.ABSENCE_TOTAL, ComparisonOperator.EQUAL, points("10"));
        AttendanceRuleSet ruleSet = new AttendanceRuleSet(List.of(
                new AttendanceRule("Alguna", List.of(high, equalToTen), RuleOutcome.REGULAR_NO_PROMOTION),
                otherwise(RuleOutcome.REGULAR)));

        assertThat(evaluator.evaluate(ruleSet, sheet("10", false)).outcome()).isEqualTo(RuleOutcome.REGULAR_NO_PROMOTION);
        assertThat(evaluator.evaluate(ruleSet, sheet("11", false)).outcome()).isEqualTo(RuleOutcome.REGULAR);
    }

    @Test
    void givenARuleSetWithoutOtherwiseRule_whenBuilt_thenIsRejected() {
        List<AttendanceRule> rules = List.of(absenceRule("Libre", ComparisonOperator.GREATER, "30", RuleOutcome.FREE));

        assertThatThrownBy(() -> new AttendanceRuleSet(rules)).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAGradesOutcomeInAnAttendanceSet_whenBuilt_thenIsRejected() {
        List<AttendanceRule> rules = List.of(otherwise(RuleOutcome.PROMOTES));

        assertThatThrownBy(() -> new AttendanceRuleSet(rules)).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAnAttendanceOutcomeInAGradesSet_whenBuilt_thenIsRejected() {
        List<GradingRule> rules = List.of(new GradingRule("Resto", List.of(), RuleOutcome.FREE, List.of()));

        assertThatThrownBy(() -> new GradingRuleSet(rules)).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAGradeInstanceInAnAttendanceSet_whenBuilt_thenIsRejected() {
        AttendanceCondition onExam = new AttendanceCondition(Connector.AND, RuleInstanceKind.EXAM, ComparisonOperator.GREATER, points("10"));
        List<AttendanceRule> rules = List.of(
                new AttendanceRule("Parcial", List.of(onExam), RuleOutcome.FREE), otherwise(RuleOutcome.REGULAR));

        assertThatThrownBy(() -> new AttendanceRuleSet(rules)).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAnAbsenceInstanceInAGradesSet_whenValidatedAgainstAnyShape_thenIsRejected() {
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(
                new GradingRule("Inasistencia", List.of(
                        new RuleCondition(Connector.AND, RuleInstance.absenceTotal(), ComparisonOperator.GREATER, null)),
                        RuleOutcome.FAILED, List.of()),
                new GradingRule("Resto", List.of(), RuleOutcome.GOES_TO_FINAL, List.of())));

        assertThatThrownBy(ruleSet::validateAgainstMaximumShape).isInstanceOf(InvalidGradingRuleSetException.class);
    }
}
