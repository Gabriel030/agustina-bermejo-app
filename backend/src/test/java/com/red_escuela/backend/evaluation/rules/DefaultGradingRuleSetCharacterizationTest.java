package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.api.PaymentsStanding;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.policy.ClosureConditionPolicy;
import com.red_escuela.backend.evaluation.policy.CourseworkOutcomeCalculator;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultGradingRuleSetCharacterizationTest {

    private static final Grade REGULAR = grade("4");
    private static final Grade APPROVAL = grade("7");
    private static final Grade PROMOTION = grade("7");

    private final CourseworkOutcomeCalculator calculator = new CourseworkOutcomeCalculator();
    private final ClosureConditionPolicy closurePolicy = new ClosureConditionPolicy();
    private final RuleSetEvaluator evaluator = new RuleSetEvaluator();

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static EvaluationScheme scheme(int exams, int coursework, boolean hasFinal) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setExamCountExpected(exams);
        scheme.setTpCountExpected(coursework);
        scheme.setHasFinal(hasFinal);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(REGULAR);
        scheme.setMinApprovalGrade(APPROVAL);
        scheme.setPromotionMinGrade(PROMOTION);
        return scheme;
    }

    private static GradeItem item(GradeItemType type, int sequence, String score) {
        GradeItem item = new GradeItem();
        item.setType(type);
        item.setSequenceNumber(sequence);
        item.setScore(grade(score));
        return item;
    }

    private record Case(String name, boolean hasFinal, List<String> exams, List<String> coursework) {
    }

    private static List<Case> cases() {
        List<Case> cases = new ArrayList<>();
        for (boolean hasFinal : new boolean[] {true, false}) {
            cases.add(new Case("8-9-TP5", hasFinal, List.of("8", "9"), List.of("5")));
            cases.add(new Case("6-9-TP5", hasFinal, List.of("6", "9"), List.of("5")));
            cases.add(new Case("2-9-TP5", hasFinal, List.of("2", "9"), List.of("5")));
            cases.add(new Case("8-9-TP3", hasFinal, List.of("8", "9"), List.of("3")));
            cases.add(new Case("7-7-TP7", hasFinal, List.of("7", "7"), List.of("7")));
            cases.add(new Case("6.99-10-TP10", hasFinal, List.of("6.99", "10"), List.of("10")));
            cases.add(new Case("4-4-TP4", hasFinal, List.of("4", "4"), List.of("4")));
            cases.add(new Case("3.99-8-TP8", hasFinal, List.of("3.99", "8"), List.of("8")));
            cases.add(new Case("falta un parcial", hasFinal, List.of("9"), List.of("5")));
            cases.add(new Case("falta el TP", hasFinal, List.of("9", "9"), List.of()));
            cases.add(new Case("falta un parcial y TP desaprobado", hasFinal, List.of("9"), List.of("3")));
        }
        return cases;
    }

    private Optional<CourseworkOutcome> today(Case testCase) {
        EvaluationScheme scheme = scheme(2, 1, testCase.hasFinal());
        List<GradeItem> items = new ArrayList<>();
        for (int index = 0; index < testCase.exams().size(); index++) {
            items.add(item(GradeItemType.EXAM, index + 1, testCase.exams().get(index)));
        }
        for (int index = 0; index < testCase.coursework().size(); index++) {
            items.add(item(GradeItemType.TP, index + 1, testCase.coursework().get(index)));
        }
        return calculator.calculate(scheme, 1, items, EnrollmentStatus.IN_PROGRESS, 1, GradeRoundingRule.UNROUNDED);
    }

    private RuleEvaluation withRuleSet(Case testCase) {
        GradingRuleSet ruleSet = DefaultGradingRuleSet.of(new GradingThresholds(REGULAR, APPROVAL, PROMOTION), testCase.hasFinal(), 2, 1);
        Map<RuleInstance, Grade> grades = new HashMap<>();
        for (int index = 0; index < testCase.exams().size(); index++) {
            grades.put(RuleInstance.exam(index + 1), grade(testCase.exams().get(index)));
        }
        for (int index = 0; index < testCase.coursework().size(); index++) {
            grades.put(RuleInstance.coursework(index + 1), grade(testCase.coursework().get(index)));
        }
        return evaluator.evaluate(ruleSet, new GradeSheet(2, 1, grades));
    }

    private static Optional<CourseworkOutcome> asCourseworkOutcome(RuleEvaluation evaluation) {
        if (evaluation.isPending()) {
            return Optional.empty();
        }
        return switch (evaluation.outcome()) {
            case FAILED -> Optional.of(new CourseworkOutcome(EnrollmentStatus.FAILED, null, null));
            case GOES_TO_FINAL -> Optional.of(new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null));
            case PROMOTES -> Optional.of(new CourseworkOutcome(EnrollmentStatus.APPROVED, evaluation.finalGrade().orElseThrow(), FinalGradeType.PROMOTION));
            case IN_PROGRESS, REGULAR, REGULAR_NO_PROMOTION, REINCORPORATES, RETAKES, FREE -> Optional.empty();
        };
    }

    @Test
    void givenTheDefaultRuleSet_whenEvaluatingEveryCase_thenOutcomeAndFinalGradeMatchTheCurrentPolicies() {
        for (Case testCase : cases()) {
            Optional<CourseworkOutcome> expected = today(testCase);
            Optional<CourseworkOutcome> actual = asCourseworkOutcome(withRuleSet(testCase));

            assertThat(actual).as(testCase.name() + " hasFinal=" + testCase.hasFinal()).isEqualTo(expected);
        }
    }

    @Test
    void givenAPromotionWithOverdueDebt_whenDecidingTheClosureCondition_thenStaysConditionalLikeToday() {
        Case promoting = new Case("8-9-TP5", true, List.of("8", "9"), List.of("5"));
        Optional<CourseworkOutcome> outcome = asCourseworkOutcome(withRuleSet(promoting));

        Optional<ClosureFinalCondition> condition = closurePolicy.decideFinalCondition(
                outcome, false, EnrollmentStatus.IN_PROGRESS, false, PaymentsStanding.NOT_OK, true, false);

        assertThat(condition).contains(ClosureFinalCondition.PROMOTION_CONDITIONAL);
    }

    @Test
    void givenASubjectWithoutFinalAndAnAverageBetweenRegularAndApproval_whenEvaluated_thenFailsExplicitly() {
        Case middling = new Case("5-6-TP5", false, List.of("5", "6"), List.of("5"));

        RuleEvaluation evaluation = withRuleSet(middling);

        assertThat(evaluation.outcome()).isEqualTo(RuleOutcome.FAILED);
        assertThat(evaluation.appliedRule()).isPresent();
    }
}
