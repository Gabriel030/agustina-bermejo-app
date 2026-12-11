package com.red_escuela.backend.evaluation.exception;

import java.time.LocalDate;

public class EvaluationDateOnSundayException extends InvalidEvaluationDateException {
    public EvaluationDateOnSundayException(LocalDate date) {
        super(date, "cae en domingo");
    }
}
