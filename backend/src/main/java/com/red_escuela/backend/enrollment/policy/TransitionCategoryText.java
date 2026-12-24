package com.red_escuela.backend.enrollment.policy;

public final class TransitionCategoryText {

    private TransitionCategoryText() {
    }

    public static String of(TransitionCategory category) {
        return switch (category) {
            case EGRESO_EN_TRAMITE -> "Egreso en trámite";
            case DATOS_FALTANTES -> "Datos faltantes";
            case PROTEGIDO_FALTA_FINAL -> "Protegido: solo le falta algún final";
            case CON_FINAL_PENDIENTE_DE_MESA -> "Con final pendiente de mesa";
            case CON_CURSADA_EN_CURSO -> "Con cursada en curso";
            case CON_APROBADAS_ELIMINADAS -> "Con aprobadas que el plan nuevo elimina";
            case CON_REGULAR_SIN_FINAL -> "Con regular sin final";
            case CON_REEMPLAZOS -> "Con materias reemplazadas";
            case CON_MATERIAS_NUEVAS -> "Con materias nuevas";
            case FUERA_DE_PLAZO -> "Fuera de plazo";
            case REINGRESO -> "Reingreso";
            case SIN_CAMBIOS -> "Sin cambios";
        };
    }
}
