package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.entity.ClassSessionRevision;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ClassSessionRevisionResponse(
        LocalDateTime editedAt,
        String author,
        @Schema(nullable = true) String previousTopic,
        @Schema(nullable = true) String newTopic,
        @Schema(nullable = true) String previousObservations,
        @Schema(nullable = true) String newObservations,
        @Schema(nullable = true) String reason) {

    public static ClassSessionRevisionResponse from(ClassSessionRevision revision) {
        var person = revision.getEditedBy().getPerson();
        return new ClassSessionRevisionResponse(
                revision.getEditedAt(), person.getName() + " " + person.getLastname(),
                revision.getPreviousTopic(), revision.getNewTopic(),
                revision.getPreviousObservations(), revision.getNewObservations(), revision.getReason());
    }
}
