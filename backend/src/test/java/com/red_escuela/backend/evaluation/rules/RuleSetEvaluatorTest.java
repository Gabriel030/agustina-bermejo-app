package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuleSetEvaluatorTest {

    private final RuleSetEvaluator evaluator = new RuleSetEvaluator();

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static RuleCondition atLeast(RuleInstance instance, String threshold) {
        return new RuleCondition(Connector.AND, instance, ComparisonOperator.GREATER_OR_EQUAL, grade(threshold));
    }

    private static GradingRule otherwise(RuleOutcome outcome) {
        return new GradingRule("En cualquier otro caso", List.of(), outcome, List.of());
    }

    private static GradeSheet sheet(int exams, int coursework, Map<RuleInstance, Grade> grades) {
        return new GradeSheet(exams, coursework, grades);
    }

    private static GradingRule bothExamsPromote() {
        return new GradingRule(
                "Promociona con ambos parciales",
                List.of(atLeast(RuleInstance.exam(1), "7"), atLeast(RuleInstance.exam(2), "7")),
                RuleOutcome.PROMOTES,
                List.of(RuleInstance.exam(1), RuleInstance.exam(2)));
    }

    @Test
    void givenBothExamsAtPromotionGrade_whenEvaluated_thenPromotesWithTheAverageOfBoth() {
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(bothExamsPromote(), otherwise(RuleOutcome.GOES_TO_FINAL)));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet,
                sheet(2, 0, Map.of(RuleInstance.exam(1), grade("7"), RuleInstance.exam(2), grade("8"))));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.PROMOTES);
        assertThat(evaluation.finalGrade()).contains(grade("7.50"));
        assertThat(evaluation.appliedRule().orElseThrow().name()).isEqualTo("Promociona con ambos parciales");
    }

    @Test
    void givenOneExamJustBelowPromotionGrade_whenEvaluated_thenFallsToTheOtherwiseRule() {
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(bothExamsPromote(), otherwise(RuleOutcome.GOES_TO_FINAL)));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet,
                sheet(2, 0, Map.of(RuleInstance.exam(1), grade("6.99"), RuleInstance.exam(2), grade("10"))));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.GOES_TO_FINAL);
        assertThat(evaluation.finalGrade()).isEmpty();
    }

    @Test
    void givenTwoRulesThatHold_whenEvaluated_thenTheFirstInOrderWins() {
        GradingRule first = new GradingRule("Primera", List.of(atLeast(RuleInstance.exam(1), "4")), RuleOutcome.GOES_TO_FINAL, List.of());
        GradingRule second = new GradingRule("Segunda", List.of(atLeast(RuleInstance.exam(1), "4")), RuleOutcome.PROMOTES, List.of());
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(first, second, otherwise(RuleOutcome.FAILED)));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet, sheet(1, 0, Map.of(RuleInstance.exam(1), grade("9"))));

        assertThat(evaluation.appliedRule().orElseThrow().name()).isEqualTo("Primera");
    }

    @Test
    void givenAMissingGradeReferencedByARule_whenEvaluated_thenIsPendingAndNamesWhatIsMissing() {
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(bothExamsPromote(), otherwise(RuleOutcome.GOES_TO_FINAL)));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet, sheet(2, 0, Map.of(RuleInstance.exam(1), grade("9"))));

        assertThat(evaluation.isPending()).isTrue();
        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.IN_PROGRESS);
        assertThat(evaluation.missing()).containsExactly(RuleInstance.exam(2));
        assertThat(evaluation.appliedRule()).isEmpty();
    }

    @Test
    void givenAnOrChain_whenOnlyTheSecondConditionHolds_thenTheRuleApplies() {
        RuleCondition lowFirst = new RuleCondition(Connector.AND, RuleInstance.exam(1), ComparisonOperator.LESS, grade("4"));
        RuleCondition lowSecond = new RuleCondition(Connector.OR, RuleInstance.exam(2), ComparisonOperator.LESS, grade("4"));
        GradingRule failing = new GradingRule("Desaprobado", List.of(lowFirst, lowSecond), RuleOutcome.FAILED, List.of());
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(failing, otherwise(RuleOutcome.GOES_TO_FINAL)));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet,
                sheet(2, 0, Map.of(RuleInstance.exam(1), grade("8"), RuleInstance.exam(2), grade("3"))));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.FAILED);
    }

    @Test
    void givenAGradeExactlyAtTheLimit_whenTheOperatorIsStrict_thenTheConditionDoesNotHold() {
        RuleCondition strict = new RuleCondition(Connector.AND, RuleInstance.exam(1), ComparisonOperator.GREATER, grade("7"));
        GradingRule promotes = new GradingRule("Estricta", List.of(strict), RuleOutcome.PROMOTES, List.of());
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(promotes, otherwise(RuleOutcome.GOES_TO_FINAL)));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet, sheet(1, 0, Map.of(RuleInstance.exam(1), grade("7"))));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.GOES_TO_FINAL);
    }

    @Test
    void givenTheSameInputsTwice_whenEvaluated_thenTheResultIsTheSame() {
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(bothExamsPromote(), otherwise(RuleOutcome.GOES_TO_FINAL)));
        GradeSheet grades = sheet(2, 0, Map.of(RuleInstance.exam(1), grade("7"), RuleInstance.exam(2), grade("8")));

        assertThat(evaluator.evaluate(ruleSet, grades)).isEqualTo(evaluator.evaluate(ruleSet, grades));
    }

    @Test
    void givenARuleSetWithoutAnOtherwiseRule_whenCreated_thenIsRejectedInSpanish() {
        assertThatThrownBy(() -> new GradingRuleSet(List.of(bothExamsPromote())))
                .isInstanceOf(InvalidGradingRuleSetException.class)
                .hasMessageContaining("en cualquier otro caso");
    }

    @Test
    void givenAnOtherwiseRuleThatIsNotLast_whenCreated_thenIsRejected() {
        assertThatThrownBy(() -> new GradingRuleSet(List.of(otherwise(RuleOutcome.FAILED), bothExamsPromote(), otherwise(RuleOutcome.GOES_TO_FINAL))))
                .isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAConditionOnAnExamTheSubjectDoesNotHave_whenValidated_thenIsRejectedNamingTheCondition() {
        GradingRule thirdExam = new GradingRule(
                "Tercer parcial", List.of(atLeast(RuleInstance.exam(3), "7")), RuleOutcome.PROMOTES, List.of());
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(thirdExam, otherwise(RuleOutcome.FAILED)));

        assertThatThrownBy(() -> ruleSet.validateAgainst(2, 1))
                .isInstanceOf(InvalidGradingRuleSetException.class)
                .hasMessageContaining("Parcial 3");
    }

    @Test
    void givenTotalAverageCondition_whenAllGradesAreLoaded_thenUsesTheAverageOfExamsAndCoursework() {
        GradingRule approved = new GradingRule(
                "Aprueba", List.of(atLeast(RuleInstance.totalAverage(), "7")), RuleOutcome.PROMOTES, List.of(RuleInstance.totalAverage()));
        GradingRuleSet ruleSet = new GradingRuleSet(List.of(approved, otherwise(RuleOutcome.FAILED)));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet, sheet(1, 1,
                Map.of(RuleInstance.exam(1), grade("8"), RuleInstance.coursework(1), grade("6"))));

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.PROMOTES);
        assertThat(evaluation.finalGrade()).contains(grade("7.00"));
    }
}
