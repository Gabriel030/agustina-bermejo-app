package com.red_escuela.backend.academicrecord.dto;

import com.red_escuela.backend.evaluation.api.EvaluationDateView;

public final class EvaluationLabels {

    private EvaluationLabels() {
    }

    public static String of(EvaluationDateView view) {
        return switch (view.kind()) {
            case EvaluationDateView.TP -> "Trabajo práctico " + view.sequence();
            case EvaluationDateView.EXAM -> "Parcial " + view.sequence();
            default -> view.sequence() == 1 ? "Final · primer llamado" : "Final · segundo llamado";
        };
    }
}
