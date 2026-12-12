package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ContactType;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ProspectContactResponse(
        Long id,
        ContactType type,
        String note,
        @Schema(nullable = true) Long authorPersonId,
        @Schema(nullable = true) String authorName,
        LocalDateTime createdAt) {

    public static ProspectContactResponse from(PersonContactNote contact, String authorName) {
        return new ProspectContactResponse(contact.getId(), contact.getType(), contact.getNote(),
                contact.getAuthorPersonId(), authorName, contact.getCreatedAt());
    }
}
