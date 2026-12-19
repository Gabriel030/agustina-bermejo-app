package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;

public record AttendanceStanding(
        long classesHeld,
        long presentClasses,
        long countableAbsences,
        long pendingJustificationAbsences,
        Percentage absencePercent,
        Percentage presencePercent,
        Percentage maxAbsencePercent,
        boolean exceedsAbsenceLimit,
        Integer allowedAbsences,
        Integer remainingAbsences,
        BigDecimal heldHours,
        BigDecimal absentHours,
        int classesWithoutSchedule,
        boolean reinstated) {

    public AttendanceStanding(long classesHeld, long presentClasses, long countableAbsences,
                              long pendingJustificationAbsences, Percentage absencePercent, Percentage presencePercent,
                              Percentage maxAbsencePercent, boolean exceedsAbsenceLimit, Integer allowedAbsences,
                              Integer remainingAbsences) {
        this(classesHeld, presentClasses, countableAbsences, pendingJustificationAbsences, absencePercent,
                presencePercent, maxAbsencePercent, exceedsAbsenceLimit, allowedAbsences, remainingAbsences, null, null, 0, false);
    }

    public AttendanceStanding reinstatedStanding() {
        return new AttendanceStanding(classesHeld, presentClasses, countableAbsences, pendingJustificationAbsences,
                absencePercent, presencePercent, maxAbsencePercent, false, allowedAbsences, remainingAbsences,
                heldHours, absentHours, classesWithoutSchedule, true);
    }

    public boolean calculable() {
        return maxAbsencePercent != null;
    }

    public String absencePercentLabel() {
        return AttendancePercentFormat.absence(absencePercent, maxAbsencePercent, exceedsAbsenceLimit);
    }
}
