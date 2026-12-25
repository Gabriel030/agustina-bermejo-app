package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.evaluation.rules.RuleCondition;
import com.red_escuela.backend.shared.domain.Grade;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "grading_rule_condition")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class GradingRuleConditionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private GradingRuleEntity rule;

    @Column(name = "position", nullable = false)
    private int position;

    @Embedded
    private PersistedRuleInstance instance;

    @Enumerated(EnumType.STRING)
    @Column(name = "operator", nullable = false, length = 20)
    private ComparisonOperator operator;

    @Column(name = "threshold", nullable = false)
    private Grade threshold;

    public static GradingRuleConditionEntity of(RuleCondition condition) {
        return GradingRuleConditionEntity.builder()
                .instance(PersistedRuleInstance.of(condition.instance()))
                .operator(condition.operator())
                .threshold(condition.threshold())
                .build();
    }

    public GradingRuleConditionEntity copy() {
        return GradingRuleConditionEntity.builder()
                .instance(PersistedRuleInstance.of(instance.toRuleInstance()))
                .operator(operator)
                .threshold(threshold)
                .build();
    }

    void attachTo(GradingRuleEntity owner, int newPosition) {
        this.rule = owner;
        this.position = newPosition;
    }
}
