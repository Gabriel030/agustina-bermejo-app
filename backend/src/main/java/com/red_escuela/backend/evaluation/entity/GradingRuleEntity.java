package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

@Entity
@Table(name = "grading_rule")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class GradingRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private GradingRuleSetVersionEntity version;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "result", nullable = false, length = 30)
    private RuleOutcome result;

    @Column(name = "otherwise", nullable = false)
    private boolean otherwise;

    @Enumerated(EnumType.STRING)
    @Column(name = "connector", nullable = false, length = 3)
    private Connector connector;

    @Builder.Default
    @OneToMany(mappedBy = "rule", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<GradingRuleConditionEntity> conditions = new ArrayList<>();

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "grading_rule_final_grade_instance", joinColumns = @JoinColumn(name = "rule_id"))
    @OrderColumn(name = "position")
    private List<PersistedRuleInstance> finalGradeFrom = new ArrayList<>();

    public static GradingRuleEntity of(String name, RuleOutcome result, Connector connector,
                                       List<GradingRuleConditionEntity> conditions, List<PersistedRuleInstance> finalGradeFrom) {
        GradingRuleEntity rule = GradingRuleEntity.builder()
                .name(name)
                .result(result)
                .otherwise(conditions.isEmpty())
                .connector(connector)
                .finalGradeFrom(new ArrayList<>(finalGradeFrom))
                .build();
        IntStream.range(0, conditions.size()).forEach(index -> {
            GradingRuleConditionEntity condition = conditions.get(index);
            condition.attachTo(rule, index + 1);
            rule.conditions.add(condition);
        });
        return rule;
    }

    public GradingRuleEntity copy() {
        List<GradingRuleConditionEntity> copiedConditions = conditions.stream().map(GradingRuleConditionEntity::copy).toList();
        List<PersistedRuleInstance> copiedInstances = finalGradeFrom.stream()
                .map(instance -> PersistedRuleInstance.of(instance.toRuleInstance()))
                .toList();
        return of(name, result, connector, copiedConditions, copiedInstances);
    }

    void attachTo(GradingRuleSetVersionEntity owner, int newPosition) {
        this.version = owner;
        this.position = newPosition;
    }
}
