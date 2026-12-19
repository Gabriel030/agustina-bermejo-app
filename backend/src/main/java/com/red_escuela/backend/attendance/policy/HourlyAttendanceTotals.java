package com.red_escuela.backend.attendance.policy;

import java.math.BigDecimal;

public record HourlyAttendanceTotals(
        BigDecimal heldHours, BigDecimal presentHours, BigDecimal absentHours, BigDecimal pendingHours,
        int classesWithoutSchedule) {

    public static HourlyAttendanceTotals empty() {
        return new HourlyAttendanceTotals(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0);
    }

    public static HourlyAttendanceTotals ofClass(BigDecimal weight, boolean present, BigDecimal absentWeight, boolean pending,
                                                 boolean withoutSchedule) {
        return new HourlyAttendanceTotals(weight, present ? weight : BigDecimal.ZERO, absentWeight,
                pending ? weight : BigDecimal.ZERO, withoutSchedule ? 1 : 0);
    }

    public HourlyAttendanceTotals plus(HourlyAttendanceTotals other) {
        return new HourlyAttendanceTotals(heldHours.add(other.heldHours), presentHours.add(other.presentHours),
                absentHours.add(other.absentHours), pendingHours.add(other.pendingHours),
                classesWithoutSchedule + other.classesWithoutSchedule);
    }
}
