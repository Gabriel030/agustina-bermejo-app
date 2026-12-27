package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;

import java.util.Optional;

public record GradingRuleSetFilter(GradingRuleFamily family) {

    public static GradingRuleSetFilter all() {
        return new GradingRuleSetFilter(null);
    }

    public Optional<GradingRuleFamily> familyOrEmpty() {
        return Optional.ofNullable(family);
    }
}
