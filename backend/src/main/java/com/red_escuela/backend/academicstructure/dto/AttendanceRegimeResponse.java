package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.AttendanceRegime;
import com.red_escuela.backend.academicstructure.entity.Program;
import io.swagger.v3.oas.annotations.media.Schema;

public record AttendanceRegimeResponse(
        Long programId, AttendanceRegime regime,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer classHourMinutes) {

    public static AttendanceRegimeResponse from(Program program) {
        return new AttendanceRegimeResponse(program.getId(), program.getAttendanceRegime(), program.getClassHourMinutes());
    }
}
