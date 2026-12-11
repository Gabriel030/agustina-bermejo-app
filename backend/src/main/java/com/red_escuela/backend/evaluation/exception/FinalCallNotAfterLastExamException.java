package com.red_escuela.backend.evaluation.exception;

import java.time.LocalDate;

public class FinalCallNotAfterLastExamException extends InvalidEvaluationDateException {
    public FinalCallNotAfterLastExamException(LocalDate date) {
        super(date, "el llamado a final debe ser posterior al último parcial");
    }
}
