package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.api.PaymentsStanding;
import com.red_escuela.backend.evaluation.domain.CourseworkOutcome;
import com.red_escuela.backend.evaluation.dto.GradingRuleSimulationResponse;
import com.red_escuela.backend.evaluation.dto.SimulateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.policy.ClosureConditionPolicy;
import com.red_escuela.backend.evaluation.rules.DefaultGradingRuleSet;
import com.red_escuela.backend.evaluation.rules.GradeSheet;
import com.red_escuela.backend.evaluation.rules.GradingRule;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.evaluation.rules.GradingThresholds;
import com.red_escuela.backend.evaluation.rules.RuleEvaluation;
import com.red_escuela.backend.evaluation.rules.RuleInstance;
import com.red_escuela.backend.evaluation.rules.RuleSetEvaluator;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;

@Component
public class GradingRuleSimulator {

    private final RuleSetEvaluator evaluator = new RuleSetEvaluator();
    private final ClosureConditionPolicy closurePolicy = new ClosureConditionPolicy();

    public GradingRuleSimulationResponse simulate(SimulateGradingRuleSetRequest request) {
        int exams = request.examCountExpected();
        int coursework = request.courseworkCountExpected();
        GradingThresholds thresholds = new GradingThresholds(
                request.minRegularGrade(),
                request.minApprovalGrade(),
                request.promotionMinGrade());
        GradingRuleSet ruleSet = DefaultGradingRuleSet.of(thresholds, request.hasFinal(), exams, coursework);
        GradeSheet sheet = new GradeSheet(exams, coursework, loadedGrades(request));

        RuleEvaluation evaluation = evaluator.evaluate(ruleSet, sheet);

        return responseOf(evaluation, request);
    }

    private static Map<RuleInstance, Grade> loadedGrades(SimulateGradingRuleSetRequest request) {
        Map<RuleInstance, Grade> grades = new HashMap<>();
        collect(grades, request.examGrades(), request.examCountExpected(), RuleInstance::exam);
        collect(grades, request.courseworkGrades(), request.courseworkCountExpected(), RuleInstance::coursework);
        return grades;
    }

    private static void collect(
            Map<RuleInstance, Grade> grades, List<Grade> loaded, int expected, IntFunction<RuleInstance> instanceOf) {
        for (int index = 0; index < Math.min(loaded.size(), expected); index++) {
            Grade grade = loaded.get(index);
            if (grade != null) {
                grades.put(instanceOf.apply(index + 1), grade);
            }
        }
    }

    private GradingRuleSimulationResponse responseOf(RuleEvaluation evaluation, SimulateGradingRuleSetRequest request) {
        Optional<ClosureFinalCondition> condition = closureConditionOf(evaluation, request);
        List<String> missing = evaluation.missing().stream().map(RuleInstance::label).toList();
        return new GradingRuleSimulationResponse(
                evaluation.isPending(),
                evaluation.outcome(),
                condition.orElse(null),
                evaluation.finalGrade().orElse(null),
                evaluation.appliedRule().map(GradingRule::name).orElse(null),
                missing);
    }

    private Optional<ClosureFinalCondition> closureConditionOf(RuleEvaluation evaluation, SimulateGradingRuleSetRequest request) {
        PaymentsStanding payments = request.overdueDebt() ? PaymentsStanding.NOT_OK : PaymentsStanding.OK;
        return closurePolicy.decideFinalCondition(
                courseworkOutcomeOf(evaluation), false, EnrollmentStatus.IN_PROGRESS, request.freeByAbsences(),
                payments, request.documentsComplete(), request.requirementsPending());
    }

    private static Optional<CourseworkOutcome> courseworkOutcomeOf(RuleEvaluation evaluation) {
        if (evaluation.isPending()) {
            return Optional.empty();
        }
        return switch (evaluation.outcome()) {
            case FAILED -> Optional.of(new CourseworkOutcome(EnrollmentStatus.FAILED, null, null));
            case GOES_TO_FINAL -> Optional.of(new CourseworkOutcome(EnrollmentStatus.REGULAR, null, null));
            case PROMOTES -> Optional.of(new CourseworkOutcome(
                    EnrollmentStatus.APPROVED, evaluation.finalGrade().orElseThrow(), FinalGradeType.PROMOTION));
            case IN_PROGRESS -> Optional.empty();
        };
    }
}
