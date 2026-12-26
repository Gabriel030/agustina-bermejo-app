package com.red_escuela.backend.graduation.certificate.approvedsubjects.snapshot;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ApprovedSubjectLine(String name, Integer year, BigDecimal grade, LocalDate approvedOn,
        boolean keptOutOfPlan, Boolean outOfAverage) {

    public ApprovedSubjectLine {
        outOfAverage = Boolean.TRUE.equals(outOfAverage);
    }

    public ApprovedSubjectLine(String name, Integer year, BigDecimal grade, LocalDate approvedOn, boolean keptOutOfPlan) {
        this(name, year, grade, approvedOn, keptOutOfPlan, false);
    }

    public ApprovedSubjectLine(String name, Integer year, BigDecimal grade, LocalDate approvedOn) {
        this(name, year, grade, approvedOn, false, false);
    }
}
