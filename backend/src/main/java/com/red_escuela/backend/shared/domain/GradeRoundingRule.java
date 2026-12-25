package com.red_escuela.backend.shared.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record GradeRoundingRule(GradeRounding courseworkMode, GradeRounding finalMode, int finalDecimals) {

    public static final int COURSEWORK_DECIMALS = 2;
    public static final int MAX_FINAL_DECIMALS = 2;
    public static final GradeRoundingRule UNROUNDED = new GradeRoundingRule(GradeRounding.NONE, GradeRounding.NONE, 2);

    public GradeRoundingRule {
        Objects.requireNonNull(courseworkMode, "courseworkMode");
        Objects.requireNonNull(finalMode, "finalMode");
        if (finalDecimals < 0 || finalDecimals > MAX_FINAL_DECIMALS) {
            throw new IllegalArgumentException("finalDecimals must be between 0 and " + MAX_FINAL_DECIMALS);
        }
    }

    public static GradeRoundingRule of(GradeRounding courseworkMode, GradeRounding finalMode, int finalDecimals) {
        return new GradeRoundingRule(courseworkMode, finalMode, finalDecimals);
    }

    public Grade courseworkGrade(BigDecimal rawAverage) {
        return courseworkMode.apply(rawAverage, COURSEWORK_DECIMALS);
    }

    public Grade finalGrade(Grade enteredGrade) {
        return finalMode.apply(enteredGrade.value(), finalDecimals);
    }
}
