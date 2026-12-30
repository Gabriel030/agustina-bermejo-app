package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;

public record ExamRightQuote(ExamRightStatus status, LocalDate freeUntil, Money amount, boolean blockedByOverdueDebt) {

    public static ExamRightQuote notApplicable() {
        return new ExamRightQuote(ExamRightStatus.NOT_APPLICABLE, null, null, false);
    }

    public static ExamRightQuote freeUntil(LocalDate freeUntil) {
        return new ExamRightQuote(ExamRightStatus.FREE, freeUntil, null, false);
    }
}
