package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TeacherSectionClassCalendarPolicyTest {

    private static final LocalDate FRIDAY = LocalDate.of(2026, 12, 11);
    private static final List<SectionSlotView> MONDAY_AND_FRIDAY = List.of(
            new SectionSlotView(DayOfWeek.MONDAY, LocalTime.of(18, 0), LocalTime.of(20, 0), "Aula 3"),
            new SectionSlotView(DayOfWeek.FRIDAY, LocalTime.of(18, 0), LocalTime.of(20, 0), "Aula 3"));

    @Test
    void nextOccurrenceIsTodayWhenTheClassHasNotStarted() {
        var next = TeacherSectionClassCalendarPolicy.nextOccurrence(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(10, 0), null, null, Set.of());

        assertThat(next).hasValueSatisfying(occurrence -> assertThat(occurrence.date()).isEqualTo(FRIDAY));
    }

    @Test
    void nextOccurrenceSkipsTodayWhenTheClassAlreadyStarted() {
        var next = TeacherSectionClassCalendarPolicy.nextOccurrence(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(19, 0), null, null, Set.of());

        assertThat(next).hasValueSatisfying(occurrence -> {
            assertThat(occurrence.date()).isEqualTo(LocalDate.of(2026, 12, 14));
            assertThat(occurrence.startTime()).isEqualTo(LocalTime.of(18, 0));
        });
    }

    @Test
    void nextOccurrenceSkipsHolidays() {
        var next = TeacherSectionClassCalendarPolicy.nextOccurrence(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(19, 0), null, null,
                Set.of(LocalDate.of(2026, 12, 14)));

        assertThat(next).hasValueSatisfying(occurrence -> assertThat(occurrence.date()).isEqualTo(LocalDate.of(2026, 12, 18)));
    }

    @Test
    void nextOccurrenceStartsAtTheTermStartWhenTheTermHasNotBegun() {
        var next = TeacherSectionClassCalendarPolicy.nextOccurrence(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(19, 0),
                LocalDate.of(2027, 3, 1), null, Set.of());

        assertThat(next).hasValueSatisfying(occurrence -> assertThat(occurrence.date()).isEqualTo(LocalDate.of(2027, 3, 1)));
    }

    @Test
    void nextOccurrenceIsEmptyAfterTheTermEnd() {
        var next = TeacherSectionClassCalendarPolicy.nextOccurrence(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(19, 0), null,
                LocalDate.of(2026, 12, 12), Set.of());

        assertThat(next).isEmpty();
    }

    @Test
    void nextOccurrenceIsEmptyWithoutSlots() {
        assertThat(TeacherSectionClassCalendarPolicy.nextOccurrence(List.of(), FRIDAY, LocalTime.NOON, null, null, Set.of())).isEmpty();
    }

    @Test
    void lastUntakenClassIsTodayOnlyOnceTheClassEnded() {
        assertThat(TeacherSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(19, 0), null, Set.of(), Set.of()))
                .hasValue(LocalDate.of(2026, 12, 7));
        assertThat(TeacherSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0), null, Set.of(), Set.of()))
                .hasValue(FRIDAY);
    }

    @Test
    void lastUntakenClassIgnoresResolvedDatesAndHolidays() {
        assertThat(TeacherSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0), null,
                Set.of(LocalDate.of(2026, 12, 7)), Set.of(FRIDAY))).hasValue(LocalDate.of(2026, 12, 4));
    }

    @Test
    void lastUntakenClassNeverGoesBeforeTheTermStart() {
        assertThat(TeacherSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0),
                LocalDate.of(2026, 12, 12), Set.of(), Set.of(FRIDAY))).isEmpty();
    }

    @Test
    void lastUntakenClassIsEmptyWhenEveryRecentClassWasResolved() {
        Set<LocalDate> resolved = java.util.stream.IntStream.rangeClosed(0, 30)
                .mapToObj(FRIDAY::minusDays)
                .collect(java.util.stream.Collectors.toSet());

        assertThat(TeacherSectionClassCalendarPolicy.lastUntakenClass(MONDAY_AND_FRIDAY, FRIDAY, LocalTime.of(21, 0), null, Set.of(), resolved))
                .isEmpty();
    }
}
