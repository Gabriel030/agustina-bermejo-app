package com.red_escuela.backend.platform.domain;

import java.util.List;

public record HealthAssessment(HealthState state, List<String> reasons, List<HealthAreaAssessment> areas) {

    public HealthAssessment {
        reasons = List.copyOf(reasons);
        areas = List.copyOf(areas);
    }

    public static HealthAssessment of(HealthState state, String reason) {
        return new HealthAssessment(state, List.of(reason), List.of());
    }

    public static HealthAssessment of(HealthState state) {
        return new HealthAssessment(state, List.of(), List.of());
    }
}
