package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.shared.domain.GradeRoundingRule;

public record GradeRoundingInForce(GradeRoundingRule rule, GradeRoundingSource source, Integer effectiveFromYear) {

    public static GradeRoundingInForce byDefault() {
        return new GradeRoundingInForce(GradeRoundingRule.UNROUNDED, GradeRoundingSource.DEFAULT, null);
    }
}
