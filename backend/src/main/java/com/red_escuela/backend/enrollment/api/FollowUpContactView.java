package com.red_escuela.backend.enrollment.api;

import java.time.LocalDateTime;

public record FollowUpContactView(Long id, Long personId, FollowUpContactKind type, String note, Long authorPersonId,
                                  LocalDateTime createdAt) {
}
