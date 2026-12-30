package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.evaluation.api.GradeProjectionView.Evaluation;
import com.red_escuela.backend.evaluation.api.GradeProjectionView.EvaluationKind;
import com.red_escuela.backend.evaluation.api.GradeProjectionView.Goal;
import com.red_escuela.backend.evaluation.api.GradeProjectionView.GoalKind;
import com.red_escuela.backend.evaluation.api.GradeProjectionView.Requirement;
import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.evaluation.rules.GradingRule;
import com.red_escuela.backend.evaluation.rules.GradingRuleSet;
import com.red_escuela.backend.evaluation.rules.RuleCondition;
import com.red_escuela.backend.evaluation.rules.RuleInstance;
import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.shared.domain.Grade;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public final class GradeProjectionPolicy {

    private static final int LOWEST_TENTHS = 10;
    private static final int HIGHEST_TENTHS = 100;

    public boolean allowsProjection(GradingRuleSet ruleSet) {
        List<GradingRule> rules = ruleSet.rules();
        for (int index = 0; index < rules.size(); index++) {
            GradingRule rule = rules.get(index);
            if (rank(rule.outcome()) < 0) {
                return false;
            }
            if (rule.isOtherwise()) {
                continue;
            }
            boolean rising = rule.conditions().stream().allMatch(GradeProjectionPolicy::rewardsHigherGrades);
            boolean falling = rule.conditions().stream().allMatch(GradeProjectionPolicy::punishesLowerGrades);
            if (!rising && !falling) {
                return false;
            }
            for (GradingRule later : rules.subList(index + 1, rules.size())) {
                int difference = rank(later.outcome()) - rank(rule.outcome());
                if (rising ? difference > 0 : difference < 0) {
                    return false;
                }
            }
        }
        return true;
    }

    public Optional<Goal> project(GoalKind kind, List<RuleInstance> slots, Map<RuleInstance, Grade> loaded,
                                  Predicate<Map<RuleInstance, Grade>> achieves) {
        List<RuleInstance> pending = slots.stream().filter(slot -> !loaded.containsKey(slot)).toList();
        if (!achieves.test(filled(loaded, pending, HIGHEST_TENTHS))) {
            if (!achieves.test(filled(Map.of(), slots, HIGHEST_TENTHS))) {
                return Optional.empty();
            }
            return Optional.of(new Goal(kind, false, List.of(), blockersOf(slots, loaded, pending, achieves)));
        }
        return Optional.of(new Goal(kind, true, requirementsOf(loaded, pending, achieves), List.of()));
    }

    private List<Requirement> requirementsOf(Map<RuleInstance, Grade> loaded, List<RuleInstance> pending,
                                             Predicate<Map<RuleInstance, Grade>> achieves) {
        int uniform = lowestUniform(loaded, pending, achieves);
        Map<RuleInstance, Grade> minimums = filled(loaded, pending, uniform);
        Map<RuleInstance, Integer> tenths = new HashMap<>();
        pending.forEach(slot -> tenths.put(slot, uniform));
        boolean lowered = true;
        while (lowered) {
            lowered = false;
            for (RuleInstance slot : pending.reversed()) {
                int candidate = tenths.get(slot) - 1;
                if (candidate < LOWEST_TENTHS) {
                    continue;
                }
                Grade previous = minimums.put(slot, gradeOf(candidate));
                if (achieves.test(minimums)) {
                    tenths.put(slot, candidate);
                    lowered = true;
                } else {
                    minimums.put(slot, previous);
                }
            }
        }
        return pending.stream().map(slot -> new Requirement(evaluationOf(slot), minimums.get(slot))).toList();
    }

    private int lowestUniform(Map<RuleInstance, Grade> loaded, List<RuleInstance> pending,
                              Predicate<Map<RuleInstance, Grade>> achieves) {
        int low = LOWEST_TENTHS;
        int high = HIGHEST_TENTHS;
        while (low < high) {
            int middle = (low + high) / 2;
            if (achieves.test(filled(loaded, pending, middle))) {
                high = middle;
            } else {
                low = middle + 1;
            }
        }
        return low;
    }

    private List<Evaluation> blockersOf(List<RuleInstance> slots, Map<RuleInstance, Grade> loaded,
                                        List<RuleInstance> pending, Predicate<Map<RuleInstance, Grade>> achieves) {
        List<RuleInstance> decisive = new ArrayList<>();
        for (RuleInstance slot : slots) {
            if (!loaded.containsKey(slot)) {
                continue;
            }
            Map<RuleInstance, Grade> improved = filled(loaded, pending, HIGHEST_TENTHS);
            improved.put(slot, gradeOf(HIGHEST_TENTHS));
            if (achieves.test(improved)) {
                decisive.add(slot);
            }
        }
        return decisive.stream().map(GradeProjectionPolicy::evaluationOf).toList();
    }

    private static Map<RuleInstance, Grade> filled(Map<RuleInstance, Grade> loaded, List<RuleInstance> slots, int tenths) {
        Map<RuleInstance, Grade> grades = new HashMap<>(loaded);
        slots.forEach(slot -> grades.put(slot, gradeOf(tenths)));
        return grades;
    }

    private static Grade gradeOf(int tenths) {
        return Grade.of(BigDecimal.valueOf(tenths, 1));
    }

    private static Evaluation evaluationOf(RuleInstance slot) {
        EvaluationKind kind = slot.kind() == RuleInstanceKind.EXAM ? EvaluationKind.EXAM : EvaluationKind.TP;
        return new Evaluation(kind, slot.number());
    }

    private static boolean rewardsHigherGrades(RuleCondition condition) {
        return condition.operator() == ComparisonOperator.GREATER_OR_EQUAL || condition.operator() == ComparisonOperator.GREATER;
    }

    private static boolean punishesLowerGrades(RuleCondition condition) {
        return condition.operator() == ComparisonOperator.LESS_OR_EQUAL || condition.operator() == ComparisonOperator.LESS;
    }

    private static int rank(RuleOutcome outcome) {
        return switch (outcome) {
            case FAILED -> 0;
            case GOES_TO_FINAL -> 1;
            case PROMOTES -> 2;
            case IN_PROGRESS, REGULAR, REGULAR_NO_PROMOTION, REINCORPORATES, RETAKES, FREE -> -1;
        };
    }
}
