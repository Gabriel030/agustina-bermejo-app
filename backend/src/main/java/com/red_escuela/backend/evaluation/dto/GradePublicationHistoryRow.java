package com.red_escuela.backend.evaluation.dto;

import java.time.LocalDateTime;

public record GradePublicationHistoryRow(String action, Long actorPersonId, String actorName, LocalDateTime occurredAt, String reason) {
}
