package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;
import java.util.List;

public record HealthEvent(HealthState fromState, HealthState toState, LocalDateTime at, List<String> reasons) {

    public HealthEvent {
        reasons = List.copyOf(reasons);
    }
}
