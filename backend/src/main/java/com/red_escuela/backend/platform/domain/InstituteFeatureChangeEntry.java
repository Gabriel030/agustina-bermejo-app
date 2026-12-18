package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;

public record InstituteFeatureChangeEntry(
        Long id,
        String code,
        boolean enabled,
        String reason,
        ActorSummary requestedBy,
        LocalDateTime requestedAt,
        InstituteFeatureChangeStatus status,
        LocalDateTime resolvedAt,
        String rejectionCode) {
}
