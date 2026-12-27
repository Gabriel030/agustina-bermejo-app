package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;

public final class StudentAttendanceRiskPolicy {

    private StudentAttendanceRiskPolicy() {
    }

    public static StudentAttendanceRisk classify(AttendanceStanding standing, Percentage nearLimitShare) {
        if (!standing.calculable() || standing.absencePercent() == null) {
            return StudentAttendanceRisk.NONE;
        }
        if (standing.exceedsAbsenceLimit()) {
            return StudentAttendanceRisk.FREE;
        }
        BigDecimal threshold = standing.maxAbsencePercent().fraction().multiply(nearLimitShare.fraction());
        boolean nearLimit = standing.countableAbsences() > 0
                && standing.absencePercent().fraction().compareTo(threshold) >= 0;
        return nearLimit ? StudentAttendanceRisk.NEAR_LIMIT : StudentAttendanceRisk.NONE;
    }

    public static StudentAttendanceRisk worst(StudentAttendanceRisk first, StudentAttendanceRisk second) {
        return first.compareTo(second) >= 0 ? first : second;
    }
}
