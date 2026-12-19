package com.red_escuela.backend.attendance.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record ReinstatementSettingResponse(
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer maxPerStudentAndCycle,
        boolean enabled) {
}
