package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarEventStatus;
import com.red_escuela.backend.academicrecord.dto.CalendarEventType;
import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.api.ActiveSectionView;
import com.red_escuela.backend.enrollment.api.StudentActiveSectionsReader;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentCalendarProviderFinalDedupTest {

    private static final LocalDate DAY = LocalDate.of(2027, 7, 2);

    private CalendarEvent event(String id, CalendarEventType type, LocalTime time, String subject, LocalDate date) {
        return new CalendarEvent(id, type, date, time, null, id, subject, null, null, CalendarEventStatus.SCHEDULED, null, null);
    }

    private List<CalendarEvent> run(List<CalendarEvent> examBoardEvents, List<CalendarEvent> evaluationEvents) {
        StudentActiveSectionsReader reader = mock(StudentActiveSectionsReader.class);
        when(reader.listActiveSectionsOfStudent(1L))
                .thenReturn(List.of(new ActiveSectionView(SectionKind.PROGRAM, 5L, "A", "Didáctica", 2L)));
        HolidayFinder holidays = mock(HolidayFinder.class);
        when(holidays.findBetween(any(), any())).thenReturn(List.of());
        CalendarEventSource examBoards = query -> examBoardEvents;
        CalendarEventSource evaluations = query -> evaluationEvents;
        return new StudentCalendarProvider(reader, holidays, List.of(examBoards, evaluations))
                .eventsOf(1L, DAY.minusDays(3), DAY.plusDays(3));
    }

    @Test
    void finalCallIsHiddenWhenAnExamBoardExistsForTheSameSubjectAndDay() {
        List<CalendarEvent> events = run(
                List.of(event("exam-1", CalendarEventType.EXAM_BOARD, LocalTime.of(19, 0), "Didáctica", DAY)),
                List.of(event("evaluation-FINAL-PROGRAM5-1", CalendarEventType.EVALUATION, null, "Didáctica", DAY)));

        assertThat(events).extracting(CalendarEvent::id).containsExactly("exam-1");
    }

    @Test
    void finalCallIsKeptWhenThereIsNoExamBoardThatDay() {
        List<CalendarEvent> events = run(
                List.of(event("exam-1", CalendarEventType.EXAM_BOARD, LocalTime.of(19, 0), "Didáctica", DAY.plusDays(1))),
                List.of(event("evaluation-FINAL-PROGRAM5-1", CalendarEventType.EVALUATION, null, "Didáctica", DAY)));

        assertThat(events).extracting(CalendarEvent::id).containsExactly("evaluation-FINAL-PROGRAM5-1", "exam-1");
    }

    @Test
    void partialsAreNeverHiddenByAnExamBoard() {
        List<CalendarEvent> events = run(
                List.of(event("exam-1", CalendarEventType.EXAM_BOARD, LocalTime.of(19, 0), "Didáctica", DAY)),
                List.of(event("evaluation-EXAM-PROGRAM5-1", CalendarEventType.EVALUATION, null, "Didáctica", DAY)));

        assertThat(events).hasSize(2);
    }
}
