package com.red_escuela.backend.platform.dto;

import org.springframework.lang.Nullable;
import com.red_escuela.backend.platform.domain.InstituteFeatureChangeEntry;
import com.red_escuela.backend.platform.domain.InstituteFeatureChangeStatus;

import java.time.LocalDateTime;

public record InstituteFeatureChangeResponse(
        Long id,
        String code,
        boolean enabled,
        String reason,
        ActorSummaryResponse requestedBy,
        LocalDateTime requestedAt,
        InstituteFeatureChangeStatus status,
        @Nullable LocalDateTime resolvedAt,
        @Nullable String rejectionCode) {

    public static InstituteFeatureChangeResponse of(InstituteFeatureChangeEntry entry) {
        return new InstituteFeatureChangeResponse(
                entry.id(), entry.code(), entry.enabled(), entry.reason(),
                ActorSummaryResponse.of(entry.requestedBy()),
                entry.requestedAt(), entry.status(), entry.resolvedAt(), entry.rejectionCode());
    }
}
