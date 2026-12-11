package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.academicstructure.api.SectionSlotView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class TeachingSectionClassCalendarPolicy {

    public static final int UNTAKEN_CLASS_LOOKBACK_DAYS = 21;

    private TeachingSectionClassCalendarPolicy() {
    }

    public static Optional<LocalDate> lastUntakenClass(List<SectionSlotView> slots, LocalDate today, LocalTime now,
            LocalDate termStart, Set<LocalDate> holidays, Set<LocalDate> resolvedDates) {
        for (int offset = 0; offset <= UNTAKEN_CLASS_LOOKBACK_DAYS; offset++) {
            LocalDate date = today.minusDays(offset);
            if (termStart != null && date.isBefore(termStart)) {
                return Optional.empty();
            }
            if (holidays.contains(date) || resolvedDates.contains(date)) {
                continue;
            }
            boolean held = slots.stream()
                    .filter(slot -> slot.dayOfWeek() == date.getDayOfWeek())
                    .anyMatch(slot -> !date.equals(today) || !slot.endTime().isAfter(now));
            if (held) {
                return Optional.of(date);
            }
        }
        return Optional.empty();
    }
}
