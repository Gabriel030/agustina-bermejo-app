package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.policy.PendingAvailability;
import com.red_escuela.backend.enrollment.policy.PendingState;

public record PlanTransitionSubjectEffectResponse(Long subjectId, String subjectName, PendingState state,
                                                  String stateLabel, PendingAvailability availability) {
}
