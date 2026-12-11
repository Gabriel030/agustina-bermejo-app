package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

public record RosterEntryResponse(
        Long enrollmentId, Long studentId, String studentName, String dni,
        @Deprecated @Schema(deprecated = true, description = "Usar absenceStanding.countableAbsences") long absenceCount,
        Percentage attendancePercent,
        @Deprecated @Schema(deprecated = true, description = "Usar absenceStanding.exceedsAbsenceLimit") boolean atRisk,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) long classesHeld,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage maxAbsenceRate,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer remainingAbsences,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage absencePercent,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) long pendingJustificationAbsences,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) AttendanceStandingResponse absenceStanding,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer attemptNumber,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String cohortCode) {
}
