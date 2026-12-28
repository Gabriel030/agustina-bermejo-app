package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;
import java.util.List;

public record HealthStatus(HealthState state, LocalDateTime since, List<String> reasons) {

    public HealthStatus {
        reasons = List.copyOf(reasons);
    }

    public static HealthStatus neverReported(LocalDateTime since) {
        return new HealthStatus(HealthState.NEVER, since, List.of());
    }
}
