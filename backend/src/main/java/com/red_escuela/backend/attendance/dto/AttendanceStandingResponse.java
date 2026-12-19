package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.api.AttendanceStanding;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record AttendanceStandingResponse(
        long classesHeld,
        long countableAbsences,
        long pendingJustificationAbsences,
        @Schema(nullable = true) Percentage absencePercent,
        @Schema(nullable = true) Percentage maxAbsencePercent,
        @Schema(nullable = true) Integer allowedAbsences,
        @Schema(nullable = true) Integer remainingAbsences,
        boolean exceedsAbsenceLimit,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) BigDecimal heldHours,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) BigDecimal absentHours,
        int classesWithoutSchedule,
        boolean reinstated) {

    public AttendanceStandingResponse(long classesHeld, long countableAbsences, long pendingJustificationAbsences,
                                      Percentage absencePercent, Percentage maxAbsencePercent, Integer allowedAbsences,
                                      Integer remainingAbsences, boolean exceedsAbsenceLimit) {
        this(classesHeld, countableAbsences, pendingJustificationAbsences, absencePercent, maxAbsencePercent,
                allowedAbsences, remainingAbsences, exceedsAbsenceLimit, null, null, 0, false);
    }

    public static AttendanceStandingResponse from(AttendanceStanding standing) {
        return new AttendanceStandingResponse(
                standing.classesHeld(), standing.countableAbsences(), standing.pendingJustificationAbsences(),
                standing.absencePercent(), standing.maxAbsencePercent(), standing.allowedAbsences(),
                standing.remainingAbsences(), standing.exceedsAbsenceLimit(), standing.heldHours(), standing.absentHours(),
                standing.classesWithoutSchedule(), standing.reinstated());
    }
}
