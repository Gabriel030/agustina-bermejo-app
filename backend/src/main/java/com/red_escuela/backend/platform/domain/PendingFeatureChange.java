package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;

public record PendingFeatureChange(Long changeId, String code, boolean enabled, LocalDateTime requestedAt) {
}
