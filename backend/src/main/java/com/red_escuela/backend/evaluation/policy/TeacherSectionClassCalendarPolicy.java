package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.academicstructure.api.SectionSlotView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class TeacherSectionClassCalendarPolicy {

    public static final int NEXT_CLASS_HORIZON_DAYS = 60;
    public static final int UNTAKEN_CLASS_LOOKBACK_DAYS = 21;

    public record Occurrence(LocalDate date, LocalTime startTime) {
    }

    private TeacherSectionClassCalendarPolicy() {
    }

    public static Optional<Occurrence> nextOccurrence(List<SectionSlotView> slots, LocalDate today, LocalTime now,
            LocalDate termStart, LocalDate termEnd, Set<LocalDate> holidays) {
        LocalDate from = termStart != null && termStart.isAfter(today) ? termStart : today;
        for (int offset = 0; offset <= NEXT_CLASS_HORIZON_DAYS; offset++) {
            LocalDate date = from.plusDays(offset);
            if (termEnd != null && date.isAfter(termEnd)) {
                return Optional.empty();
            }
            if (holidays.contains(date)) {
                continue;
            }
            Optional<LocalTime> start = slots.stream()
                    .filter(slot -> slot.dayOfWeek() == date.getDayOfWeek())
                    .filter(slot -> !date.equals(today) || !slot.startTime().isBefore(now))
                    .map(SectionSlotView::startTime)
                    .min(LocalTime::compareTo);
            if (start.isPresent()) {
                return Optional.of(new Occurrence(date, start.get()));
            }
        }
        return Optional.empty();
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
