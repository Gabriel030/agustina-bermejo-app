package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ContactType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ProspectContactListItemResponse(
        Long id,
        Long studentId,
        String prospectName,
        ContactType type,
        String note,
        @Schema(nullable = true) Long authorPersonId,
        @Schema(nullable = true) String authorName,
        LocalDateTime createdAt) {
}
