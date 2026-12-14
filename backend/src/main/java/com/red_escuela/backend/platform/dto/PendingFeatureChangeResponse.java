package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.PendingFeatureChange;

import java.time.LocalDateTime;

public record PendingFeatureChangeResponse(Long changeId, String code, boolean enabled, LocalDateTime requestedAt) {

    public static PendingFeatureChangeResponse of(PendingFeatureChange change) {
        return new PendingFeatureChangeResponse(change.changeId(), change.code(), change.enabled(), change.requestedAt());
    }
}
