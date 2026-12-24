package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import com.red_escuela.backend.enrollment.policy.TransitionCategoryText;

public record PlanTransitionCategoryResponse(TransitionCategory code, String label) {

    public static PlanTransitionCategoryResponse of(TransitionCategory category) {
        return new PlanTransitionCategoryResponse(category, TransitionCategoryText.of(category));
    }
}
