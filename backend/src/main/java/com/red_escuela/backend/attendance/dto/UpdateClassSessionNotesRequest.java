package com.red_escuela.backend.attendance.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateClassSessionNotesRequest(
        String topic, String observations, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String reason) {
}
