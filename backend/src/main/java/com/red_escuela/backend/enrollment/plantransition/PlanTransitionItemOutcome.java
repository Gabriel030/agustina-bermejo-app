package com.red_escuela.backend.enrollment.plantransition;

public enum PlanTransitionItemOutcome {
    KEPT_APPROVED,
    TRANSFERRED_APPROVAL,
    STILL_REQUIRED,
    NEWLY_REQUIRED,
    NO_LONGER_REQUIRED,
    KEPT_OUT_OF_PLAN,
    REGULARITY_CARRIED,
    LEGACY_FINAL_ALLOWED
}
