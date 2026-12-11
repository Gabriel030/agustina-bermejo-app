package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class TeachingSectionClassCalendarPolicyTest {

    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);
    private static final List<SectionSlotView> MONDAY_AND_FRIDAY = List.of(
            new SectionSlotView(DayOfWeek.MONDAY, LocalTime.of(18, 0), LocalTime.of(20, 0), "Aula 3"),
            new SectionSlotView(DayOfWeek.FRIDAY, LocalTime.of(18, 0), LocalTime.of(20, 0), "Aula 3"));

    @Test
    void lastUntakenClassIsTodayOnlyOnceTheClassEnded() {
        assertThat(TeachingSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(19, 0), null,
                Set.of(), Set.of())).hasValue(LocalDate.of(2026, 12, 7));
        assertThat(TeachingSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0), null,
                Set.of(), Set.of())).hasValue(FRIDAY);
    }

    @Test
    void lastUntakenClassIgnoresResolvedDatesAndHolidays() {
        assertThat(TeachingSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0), null,
                Set.of(LocalDate.of(2026, 12, 7)), Set.of(FRIDAY))).hasValue(LocalDate.of(2026, 12, 4));
    }

    @Test
    void lastUntakenClassNeverGoesBeforeTheTermStart() {
        assertThat(TeachingSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0),
                LocalDate.of(2026, 12, 12), Set.of(), Set.of(FRIDAY))).isEmpty();
    }

    @Test
    void lastUntakenClassIsEmptyWhenEveryRecentClassWasResolved() {
        Set<LocalDate> resolved = IntStream.rangeClosed(0, 30).mapToObj(FRIDAY::minusDays).collect(Collectors.toSet());

        assertThat(TeachingSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0), null,
                Set.of(), resolved)).isEmpty();
    }

    @Test
    void lastUntakenClassIsEmptyWithoutSlots() {
        assertThat(TeachingSectionClassCalendarPolicy.lastUntakenClass(List.of(), FRIDAY, LocalTime.NOON, null, Set.of(),
                Set.of())).isEmpty();
    }
}
