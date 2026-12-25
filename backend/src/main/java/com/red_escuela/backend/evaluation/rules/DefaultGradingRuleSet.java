package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

public final class DefaultGradingRuleSet {

    private DefaultGradingRuleSet() {
    }

    public static GradingRuleSet systemTemplate() {
        GradingThresholds thresholds = new GradingThresholds(
                Grade.of(new BigDecimal("4")), Grade.of(new BigDecimal("7")), Grade.of(new BigDecimal("7")));
        return of(thresholds, true, 2, 1);
    }

    public static GradingRuleSet of(GradingThresholds thresholds, boolean hasFinal, int exams, int coursework) {
        if (exams + coursework == 0) {
            throw InvalidGradingRuleSetException.noInstances();
        }
        return hasFinal ? withFinal(thresholds, exams, coursework) : withoutFinal(thresholds, exams, coursework);
    }

    private static GradingRuleSet withFinal(GradingThresholds thresholds, int exams, int coursework) {
        Grade minRegular = require(thresholds.minRegular(), "mínima de regular");
        List<GradingRule> rules = new ArrayList<>();
        if (coursework > 0) {
            rules.add(failedBelow("Trabajo práctico desaprobado", RuleInstance::coursework, coursework, minRegular));
        }
        if (exams > 0 && thresholds.promotion() != null) {
            rules.add(promotesWithExams(exams, thresholds.promotion()));
        }
        if (exams > 0) {
            rules.add(failedBelow("Parcial desaprobado", RuleInstance::exam, exams, minRegular));
        }
        rules.add(otherwise("Regular, va a final", RuleOutcome.GOES_TO_FINAL));
        return new GradingRuleSet(rules);
    }

    private static GradingRuleSet withoutFinal(GradingThresholds thresholds, int exams, int coursework) {
        Grade minApproval = require(thresholds.minApproval(), "mínima de aprobación");
        List<GradingRule> rules = new ArrayList<>();
        if (coursework > 0 && thresholds.minRegular() != null) {
            rules.add(failedBelow("Trabajo práctico desaprobado", RuleInstance::coursework, coursework, thresholds.minRegular()));
        }
        rules.add(approvesByTotalAverage(exams, coursework, minApproval));
        rules.add(otherwise("No alcanza la nota de aprobación", RuleOutcome.FAILED));
        return new GradingRuleSet(rules);
    }

    private static Grade require(Grade threshold, String thresholdName) {
        if (threshold == null) {
            throw InvalidGradingRuleSetException.missingThreshold(thresholdName);
        }
        return threshold;
    }

    private static GradingRule failedBelow(String name, IntFunction<RuleInstance> instanceOf, int count, Grade threshold) {
        List<RuleCondition> conditions = IntStream.rangeClosed(1, count)
                .mapToObj(number -> new RuleCondition(
                        number == 1 ? Connector.AND : Connector.OR, instanceOf.apply(number), ComparisonOperator.LESS, threshold))
                .toList();
        return new GradingRule(name, conditions, RuleOutcome.FAILED, List.of());
    }

    private static GradingRule promotesWithExams(int exams, Grade promotion) {
        List<RuleInstance> instances = IntStream.rangeClosed(1, exams).mapToObj(RuleInstance::exam).toList();
        return new GradingRule("Promociona con todos los parciales", atLeast(instances, promotion), RuleOutcome.PROMOTES, instances);
    }

    private static GradingRule approvesByTotalAverage(int exams, int coursework, Grade minApproval) {
        List<RuleInstance> examInstances = IntStream.rangeClosed(1, exams).mapToObj(RuleInstance::exam).toList();
        List<RuleInstance> allInstances = new ArrayList<>(examInstances);
        IntStream.rangeClosed(1, coursework).mapToObj(RuleInstance::coursework).forEach(allInstances::add);
        List<RuleCondition> conditions = new ArrayList<>(atLeast(examInstances, minApproval));
        conditions.add(new RuleCondition(Connector.AND, RuleInstance.totalAverage(), ComparisonOperator.GREATER_OR_EQUAL, minApproval));
        return new GradingRule("Aprueba por promedio total", conditions, RuleOutcome.PROMOTES, allInstances);
    }

    private static List<RuleCondition> atLeast(List<RuleInstance> instances, Grade threshold) {
        return instances.stream()
                .map(instance -> new RuleCondition(Connector.AND, instance, ComparisonOperator.GREATER_OR_EQUAL, threshold))
                .toList();
    }

    private static GradingRule otherwise(String name, RuleOutcome outcome) {
        return new GradingRule(name, List.of(), outcome, List.of());
    }
}
