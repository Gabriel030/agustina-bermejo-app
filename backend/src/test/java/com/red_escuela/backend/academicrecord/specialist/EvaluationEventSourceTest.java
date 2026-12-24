package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarOwner;
import com.red_escuela.backend.academicrecord.dto.CalendarEventType;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.api.ActiveSectionView;
import com.red_escuela.backend.evaluation.api.EvaluationDateView;
import com.red_escuela.backend.evaluation.api.SectionEvaluationDatesFinder;
import com.red_escuela.backend.evaluation.api.SectionEvaluationDatesView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EvaluationEventSourceTest {

    @Mock
    private SectionEvaluationDatesFinder datesFinder;

    private CalendarQuery query(List<ActiveSectionView> sections, LocalDate from, LocalDate to) {
        return new CalendarQuery(CalendarOwner.student(1L), from, to, sections, List.of());
    }

    @Test
    void emitsAllDayEventsOnlyForDatedEvaluationsInsideTheRange() {
        ActiveSectionView section = new ActiveSectionView(SectionKind.PROGRAM, 5L, "A", "Didáctica", 2L);
        when(datesFinder.findPublishedOfProgramSections(anyCollection())).thenReturn(Map.of(5L,
                new SectionEvaluationDatesView(true, List.of(
                        new EvaluationDateView("TP", 1, LocalDate.of(2027, 4, 16)),
                        new EvaluationDateView("EXAM", 1, LocalDate.of(2027, 6, 1)),
                        new EvaluationDateView("EXAM", 2, null)))));

        List<CalendarEvent> events = new EvaluationEventSource(datesFinder)
                .eventsFor(query(List.of(section), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 30)));

        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event.type()).isEqualTo(CalendarEventType.EVALUATION);
            assertThat(event.title()).isEqualTo("Trabajo práctico 1");
            assertThat(event.subjectName()).isEqualTo("Didáctica");
            assertThat(event.startTime()).isNull();
            assertThat(event.date()).isEqualTo(LocalDate.of(2027, 4, 16));
        });
    }

    @Test
    void sectionsWithoutPublishedDatesProduceNoEvents() {
        ActiveSectionView section = new ActiveSectionView(SectionKind.COURSE, 7L, "B", "Curso", 2L);
        when(datesFinder.findPublishedOfCourseSections(anyCollection())).thenReturn(Map.of());
        when(datesFinder.findPublishedOfProgramSections(anyCollection())).thenReturn(Map.of());

        assertThat(new EvaluationEventSource(datesFinder)
                .eventsFor(query(List.of(section), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 30)))).isEmpty();
    }

    @Test
    void doesNotQueryWhenTheStudentHasNoActiveSections() {
        assertThat(new EvaluationEventSource(datesFinder)
                .eventsFor(query(List.of(), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 4, 30)))).isEmpty();
        verifyNoInteractions(datesFinder);
    }
}
