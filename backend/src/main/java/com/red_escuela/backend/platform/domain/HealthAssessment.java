package com.red_escuela.backend.platform.domain;

import java.util.List;

public record HealthAssessment(HealthState state, List<String> reasons) {

    public HealthAssessment {
        reasons = List.copyOf(reasons);
    }

    public static HealthAssessment of(HealthState state, String reason) {
        return new HealthAssessment(state, List.of(reason));
    }

    public static HealthAssessment of(HealthState state) {
        return new HealthAssessment(state, List.of());
    }
}
