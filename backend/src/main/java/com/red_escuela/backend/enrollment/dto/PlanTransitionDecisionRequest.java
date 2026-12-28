package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.plantransition.PlanTransitionDecision;
import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PlanTransitionDecisionRequest(@NotNull PlanTransitionDecision decision,
                                            @Size(max = 500) String reason,
                                            List<Long> candidateIds,
                                            TransitionCategory category) {

    @AssertTrue(message = "Indicá alumnos o una categoría, no ambos")
    public boolean isTargetValid() {
        return (category == null) != (candidateIds == null || candidateIds.isEmpty());
    }

    @AssertTrue(message = "La decisión no puede quedar pendiente")
    public boolean isDecisionFinal() {
        return decision != PlanTransitionDecision.PENDING;
    }

    public String normalizedReason() {
        return reason == null || reason.isBlank() ? null : reason.strip();
    }
}
