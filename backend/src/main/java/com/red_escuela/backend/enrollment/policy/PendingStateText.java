package com.red_escuela.backend.enrollment.policy;

public final class PendingStateText {

    private PendingStateText() {
    }

    public static String of(PendingState state) {
        return switch (state) {
            case APPROVED -> "Aprobada";
            case KEPT_APPROVED -> "Conservada";
            case TRANSFERRED -> "Aprobada por cambio de plan";
            case KEPT_OUT_OF_PLAN -> "Aprobada (fuera del plan actual)";
            case REQUIRED -> "Pendiente";
            case NEWLY_REQUIRED -> "Nueva obligatoria";
            case NO_LONGER_REQUIRED -> "Ya no se exige";
        };
    }
}
