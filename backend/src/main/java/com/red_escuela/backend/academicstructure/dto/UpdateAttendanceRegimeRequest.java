package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.AttendanceRegime;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateAttendanceRegimeRequest(
        @NotNull AttendanceRegime regime,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer classHourMinutes) {
}
