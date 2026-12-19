package com.red_escuela.backend.billing.mirror.dto;

import java.time.LocalDateTime;

public record MirrorExternalPayerMarkResponse(Long id, Long programEnrollmentId, String programName, String reason, LocalDateTime markedAt,
        String markedByName, boolean active, LocalDateTime endedAt, String endedByName, String endReason) {
}
