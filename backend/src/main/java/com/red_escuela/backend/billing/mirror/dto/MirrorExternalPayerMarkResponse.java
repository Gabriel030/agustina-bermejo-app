package com.red_escuela.backend.billing.mirror.dto;

import java.time.LocalDateTime;
import org.springframework.lang.Nullable;

public record MirrorExternalPayerMarkResponse(Long id, @Nullable Long programEnrollmentId, @Nullable String programName, String reason,
        LocalDateTime markedAt, @Nullable String markedByName, boolean active, @Nullable LocalDateTime endedAt, @Nullable String endedByName,
        @Nullable String endReason) {
}
