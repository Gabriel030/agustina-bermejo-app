package com.red_escuela.backend.evaluation.api;

import java.time.LocalDate;

public record EvaluationDateView(String kind, int sequence, LocalDate date) {

    public static final String TP = "TP";
    public static final String EXAM = "EXAM";
    public static final String FINAL = "FINAL";
}
