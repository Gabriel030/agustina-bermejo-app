package com.red_escuela.backend.attendance.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AssignAbsenceTypeRequest(
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) Long absenceTypeId) {
}
