package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.HealthStatus;

import java.time.LocalDateTime;
import java.util.List;

public record HealthStatusResponse(HealthState state, LocalDateTime since, List<String> reasons) {

    public static HealthStatusResponse of(HealthStatus status) {
        return new HealthStatusResponse(status.state(), status.since(), status.reasons());
    }
}
