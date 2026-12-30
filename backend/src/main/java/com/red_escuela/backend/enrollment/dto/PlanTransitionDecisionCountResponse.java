package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionDecision;

public record PlanTransitionDecisionCountResponse(PlanTransitionDecision decision, long count) {
}
