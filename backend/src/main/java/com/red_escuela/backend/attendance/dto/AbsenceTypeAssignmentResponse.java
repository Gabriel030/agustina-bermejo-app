package com.red_escuela.backend.attendance.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AbsenceTypeAssignmentResponse(
        Long attendanceId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) Long absenceTypeId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) String absenceTypeName) {
}
