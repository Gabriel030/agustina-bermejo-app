package com.red_escuela.backend.enrollment.policy;

public class PlanTransitionRecommendationPolicy {

    public TransitionRecommendation recommend(TransitionAssessment assessment) {
        return switch (assessment.verdict()) {
            case CANDIDATE -> recommendForCandidate(assessment);
            case PROTECTED -> TransitionRecommendation.exclude(
                    "Tiene todas las cursadas y solo le faltan finales: termina con su resolución");
            case BLOCKED -> recommendForBlocked(assessment);
            case EXCLUDED -> TransitionRecommendation.exclude("No es alcanzado por el pase");
        };
    }

    private TransitionRecommendation recommendForCandidate(TransitionAssessment assessment) {
        if (hasOpenWork(assessment)) {
            return TransitionRecommendation.postpone("Tiene una cursada en curso o un final pendiente de mesa: esperar a que cierre");
        }
        if (assessment.categories().contains(TransitionCategory.FUERA_DE_PLAZO)) {
            return TransitionRecommendation.apply("Está fuera de plazo y no tiene egreso en trámite");
        }
        return TransitionRecommendation.exclude("Está dentro del plazo: termina con su resolución");
    }

    private TransitionRecommendation recommendForBlocked(TransitionAssessment assessment) {
        if (assessment.categories().contains(TransitionCategory.DATOS_FALTANTES)) {
            return TransitionRecommendation.postpone("Faltan datos para evaluarlo: completarlos antes de decidir");
        }
        return TransitionRecommendation.postpone("Tiene un egreso en trámite: esperar a que se cierre");
    }

    private boolean hasOpenWork(TransitionAssessment assessment) {
        return assessment.categories().contains(TransitionCategory.CON_CURSADA_EN_CURSO)
                || assessment.categories().contains(TransitionCategory.CON_FINAL_PENDIENTE_DE_MESA);
    }
}
