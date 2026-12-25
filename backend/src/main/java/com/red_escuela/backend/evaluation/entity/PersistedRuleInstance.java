package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.evaluation.rules.RuleInstance;
import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class PersistedRuleInstance {

    @Enumerated(EnumType.STRING)
    @Column(name = "instance_kind", nullable = false, length = 20)
    private RuleInstanceKind kind;

    @Column(name = "instance_number", nullable = false)
    private int number;

    public static PersistedRuleInstance of(RuleInstance instance) {
        return new PersistedRuleInstance(instance.kind(), instance.number());
    }

    public RuleInstance toRuleInstance() {
        return new RuleInstance(kind, number);
    }
}
