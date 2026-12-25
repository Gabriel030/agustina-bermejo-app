package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.domain.AppliedGradingRule;
import com.red_escuela.backend.evaluation.domain.GradingRuleDecision;
import com.red_escuela.backend.evaluation.domain.ResolvedGradingRuleSet;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.policy.RuleEvaluationOutcomePolicy;
import com.red_escuela.backend.evaluation.rules.DefaultGradingRuleSet;
import com.red_escuela.backend.evaluation.rules.GradeSheet;
import com.red_escuela.backend.evaluation.rules.GradingRule;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.evaluation.rules.GradingThresholds;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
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
public class ClosureGradingRuleDecider {

    private final RuleSetEvaluator evaluator = new RuleSetEvaluator();
    private final RuleEvaluationOutcomePolicy outcomePolicy = new RuleEvaluationOutcomePolicy();

    public GradingRuleDecision decideWithAssignedRuleSet(
            ResolvedGradingRuleSet resolved, EvaluationScheme scheme, int courseworkCount, List<GradeItem> items) {
        Optional<RuleEvaluation> evaluation = evaluate(resolved.ruleSet(), scheme, courseworkCount, items);
        return new GradingRuleDecision(
                evaluation.flatMap(outcomePolicy::courseworkOutcomeOf),
                evaluation.flatMap(decided -> appliedRuleOf(resolved.ruleSetVersionId(), resolved.ruleSet(), decided)));
    }

    public Optional<AppliedGradingRule> findAppliedSystemTemplateRule(EvaluationScheme scheme, int courseworkCount, List<GradeItem> items) {
        Optional<GradingRuleSet> template = systemTemplateOf(scheme, courseworkCount);
        return template.flatMap(ruleSet -> evaluate(ruleSet, scheme, courseworkCount, items)
                .flatMap(decided -> appliedRuleOf(null, ruleSet, decided)));
    }

    private Optional<RuleEvaluation> evaluate(GradingRuleSet ruleSet, EvaluationScheme scheme, int courseworkCount, List<GradeItem> items) {
        int exams = scheme.getExamCountExpected() == null ? 0 : scheme.getExamCountExpected();
        GradeSheet sheet = new GradeSheet(exams, courseworkCount, loadedGrades(items, exams, courseworkCount));
        try {
            return Optional.of(evaluator.evaluate(ruleSet, sheet));
        } catch (InvalidGradingRuleSetException e) {
            return Optional.empty();
        }
    }

    private Optional<GradingRuleSet> systemTemplateOf(EvaluationScheme scheme, int courseworkCount) {
        int exams = scheme.getExamCountExpected() == null ? 0 : scheme.getExamCountExpected();
        GradingThresholds thresholds = new GradingThresholds(
                scheme.getMinRegularGrade(), scheme.getMinApprovalGrade(), scheme.getPromotionMinGrade());
        try {
            return Optional.of(DefaultGradingRuleSet.of(thresholds, Boolean.TRUE.equals(scheme.getHasFinal()), exams, courseworkCount));
        } catch (InvalidGradingRuleSetException e) {
            return Optional.empty();
        }
    }

    private Optional<AppliedGradingRule> appliedRuleOf(Long ruleSetVersionId, GradingRuleSet ruleSet, RuleEvaluation evaluation) {
        Optional<GradingRule> applied = evaluation.appliedRule();
        return applied.map(rule -> new AppliedGradingRule(ruleSetVersionId, positionOf(ruleSet, rule), rule.name()));
    }

    private int positionOf(GradingRuleSet ruleSet, GradingRule rule) {
        for (int index = 0; index < ruleSet.rules().size(); index++) {
            if (ruleSet.rules().get(index) == rule) {
                return index + 1;
            }
        }
        throw new IllegalStateException("La regla aplicada no pertenece al conjunto evaluado");
    }

    private Map<RuleInstance, Grade> loadedGrades(List<GradeItem> items, int exams, int courseworkCount) {
        Map<RuleInstance, Grade> grades = new HashMap<>();
        collect(grades, items, GradeItemType.EXAM, exams, RuleInstance::exam);
        collect(grades, items, GradeItemType.TP, courseworkCount, RuleInstance::coursework);
        return grades;
    }

    private void collect(Map<RuleInstance, Grade> grades, List<GradeItem> items, GradeItemType type, int expected,
                         IntFunction<RuleInstance> instanceOf) {
        items.stream()
                .filter(item -> item.getType() == type)
                .filter(item -> item.getScore() != null && item.getSequenceNumber() != null)
                .filter(item -> item.getSequenceNumber() >= 1 && item.getSequenceNumber() <= expected)
                .forEach(item -> grades.put(instanceOf.apply(item.getSequenceNumber()), item.getScore()));
    }
}
