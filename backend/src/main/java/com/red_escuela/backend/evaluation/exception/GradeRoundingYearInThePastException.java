package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class GradeRoundingYearInThePastException extends BadRequestException {

    private static final String MESSAGE_FORMAT = "El redondeo no puede regir desde el ciclo %d: ya pasó (ciclo actual %d)";

    private GradeRoundingYearInThePastException(int effectiveFromYear, int currentYear) {
        super(String.format(MESSAGE_FORMAT, effectiveFromYear, currentYear));
    }

    public static GradeRoundingYearInThePastException of(int effectiveFromYear, int currentYear) {
        return new GradeRoundingYearInThePastException(effectiveFromYear, currentYear);
    }
}
