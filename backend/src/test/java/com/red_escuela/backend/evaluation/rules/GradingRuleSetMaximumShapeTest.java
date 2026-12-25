package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GradingRuleSetMaximumShapeTest {

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static GradingRuleSet failingBelowFour(RuleInstance instance) {
        GradingRule fails = new GradingRule("Desaprobado",
                List.of(new RuleCondition(Connector.AND, instance, ComparisonOperator.LESS, grade("4"))), RuleOutcome.FAILED, List.of());
        GradingRule otherwise = new GradingRule("Resto", List.of(), RuleOutcome.GOES_TO_FINAL, List.of());
        return new GradingRuleSet(List.of(fails, otherwise));
    }

    @Test
    void givenTheLastExamAndTheLastCourseworkAllowed_whenValidated_thenPasses() {
        assertThatCode(() -> failingBelowFour(RuleInstance.exam(GradingRuleLimits.MAX_EXAMS)).validateAgainstMaximumShape())
                .doesNotThrowAnyException();
        assertThatCode(() -> failingBelowFour(RuleInstance.coursework(GradingRuleLimits.MAX_COURSEWORK)).validateAgainstMaximumShape())
                .doesNotThrowAnyException();
    }

    @Test
    void givenAnExamBeyondTheMaximum_whenValidated_thenIsRejected() {
        assertThatThrownBy(() -> failingBelowFour(RuleInstance.exam(GradingRuleLimits.MAX_EXAMS + 1)).validateAgainstMaximumShape())
                .isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenCourseworkBeyondTheMaximum_whenValidated_thenIsRejected() {
        assertThatThrownBy(() -> failingBelowFour(RuleInstance.coursework(GradingRuleLimits.MAX_COURSEWORK + 1)).validateAgainstMaximumShape())
                .isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenExamNumberZero_whenValidated_thenIsRejected() {
        assertThatThrownBy(() -> failingBelowFour(RuleInstance.exam(0)).validateAgainstMaximumShape())
                .isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenTheSystemTemplate_whenBuilt_thenItIsTheFinalPathWithTwoExamsAndOneCourseworkAtFourSevenSeven() {
        GradingRuleSet template = DefaultGradingRuleSet.systemTemplate();
        GradingThresholds thresholds = new GradingThresholds(grade("4"), grade("7"), grade("7"));

        assertThat(template).isEqualTo(DefaultGradingRuleSet.of(thresholds, true, 2, 1));
        assertThat(template.rules()).hasSize(4);
    }
}
