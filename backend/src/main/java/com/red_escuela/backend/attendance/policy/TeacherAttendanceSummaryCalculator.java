package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;

import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class TeacherAttendanceSummaryCalculator {

    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);

    public record Slot(TeacherAttendanceStatus status, Long minutes) {
    }

    public record Summary(
            int recordedClasses, int classesWithoutSchedule, BigDecimal presentHours, BigDecimal lateHours,
            BigDecimal absentHours, BigDecimal justifiedHours, BigDecimal scheduledHours,
            Percentage attendancePercent, Percentage punctualityPercent) {
    }

    public Summary summarize(List<Slot> slots) {
        long present = 0;
        long late = 0;
        long absent = 0;
        long justified = 0;
        int withoutSchedule = 0;
        for (Slot slot : slots) {
            if (slot.minutes() == null) {
                withoutSchedule++;
                continue;
            }
            switch (slot.status()) {
                case PRESENT -> present += slot.minutes();
                case LATE -> late += slot.minutes();
                case ABSENT -> absent += slot.minutes();
                case JUSTIFIED -> justified += slot.minutes();
            }
        }
        long total = present + late + absent + justified;
        return new Summary(slots.size(), withoutSchedule, hours(present), hours(late), hours(absent), hours(justified),
                hours(total), Percentage.ratio(present + late, total).orElse(null),
                Percentage.ratio(present, present + late).orElse(null));
    }

    private BigDecimal hours(long minutes) {
        return BigDecimal.valueOf(minutes).divide(MINUTES_PER_HOUR, 2, RoundingMode.HALF_UP);
    }
}
