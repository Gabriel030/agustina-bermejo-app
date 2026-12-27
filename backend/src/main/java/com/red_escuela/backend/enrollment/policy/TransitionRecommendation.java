package com.red_escuela.backend.enrollment.policy;

public record TransitionRecommendation(PlanTransitionRecommendation recommendation, String reason) {

    public static TransitionRecommendation apply(String reason) {
        return new TransitionRecommendation(PlanTransitionRecommendation.APPLY, reason);
    }

    public static TransitionRecommendation postpone(String reason) {
        return new TransitionRecommendation(PlanTransitionRecommendation.POSTPONE, reason);
    }

    public static TransitionRecommendation exclude(String reason) {
        return new TransitionRecommendation(PlanTransitionRecommendation.EXCLUDE, reason);
    }
}
