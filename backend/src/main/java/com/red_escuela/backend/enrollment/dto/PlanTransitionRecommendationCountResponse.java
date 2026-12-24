package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.policy.PlanTransitionRecommendation;

public record PlanTransitionRecommendationCountResponse(PlanTransitionRecommendation recommendation, long total) {
}
