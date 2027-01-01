package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.domain.CoveringAccess;
import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record CoveringAttendanceResponse(
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long classSessionId,
        CoveringAccess access,
        List<CoveringTeacher> teachers,
        List<RosterEntryResponse> roster,
        List<CoveringEntry> entries) {

    public record CoveringTeacher(
            Long instructorId,
            String fullName,
            @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) TeacherAttendanceStatus status) {
    }

    public record CoveringEntry(Long enrollmentId, AttendanceStatus status) {
    }
}
