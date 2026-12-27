package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;

public record InstanceHealthSnapshot(
        Long instituteId,
        String instituteName,
        InstituteEnvironment environment,
        HealthState state,
        LocalDateTime lastSeenAt) {
}
