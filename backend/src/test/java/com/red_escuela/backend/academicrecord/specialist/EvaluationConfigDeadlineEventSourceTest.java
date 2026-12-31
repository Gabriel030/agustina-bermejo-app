package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarEventStatus;
import com.red_escuela.backend.academicrecord.dto.CalendarEventType;
import com.red_escuela.backend.academicrecord.dto.CalendarOwner;
import com.red_escuela.backend.academicstructure.api.SectionTermEndFinder;
import com.red_escuela.backend.academicstructure.api.TermPeriodFinder;
import com.red_escuela.backend.academicstructure.api.TermPeriodView;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.api.ActiveSectionView;
import com.red_escuela.backend.identity.api.InstitutionAcademicSettings;
import com.red_escuela.backend.identity.api.InstitutionAcademicSettingsReader;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EvaluationConfigDeadlineEventSourceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 3, 1);
    private static final LocalDate TO = LocalDate.of(2026, 3, 31);

    private final TermPeriodFinder termPeriodFinder = mock(TermPeriodFinder.class);
    private final InstitutionAcademicSettingsReader settingsReader = mock(InstitutionAcademicSettingsReader.class);
    private final SectionTermEndFinder sectionTermEndFinder = mock(SectionTermEndFinder.class);
    private final EvaluationConfigDeadlineEventSource source =
            new EvaluationConfigDeadlineEventSource(termPeriodFinder, sectionTermEndFinder, settingsReader);

    private final ActiveSectionView section = new ActiveSectionView(SectionKind.COURSE, 10L, "Comision A", "Anatomia", 5L);

    private void givenTermStartingOn(LocalDateTime start, int dueDays) {
        when(termPeriodFinder.findPeriods(any())).thenReturn(Map.of(5L,
                new TermPeriodView(5L, start, LocalDateTime.of(2026, 6, 30, 0, 0))));
        when(sectionTermEndFinder.findCourseSectionPeriods(any())).thenReturn(Map.of(10L,
                new TermPeriodView(null, start, LocalDateTime.of(2026, 6, 30, 0, 0))));
        when(settingsReader.read()).thenReturn(settings(dueDays));
    }

    private static InstitutionAcademicSettings settings(int dueDays) {
        InstitutionAcademicSettings defaults = InstitutionAcademicSettings.DEFAULTS;
        return new InstitutionAcademicSettings(defaults.justificationDeadlineBusinessDays(), dueDays,
                defaults.announcementEmailEnabled(), defaults.approvalPendingValidityYears());
    }

    private List<CalendarEvent> eventsFor(CalendarOwner owner) {
        return source.eventsFor(new CalendarQuery(owner, FROM, TO, List.of(section), List.of()));
    }

    @Test
    void instructorSeesTheDeadlineAsTermStartPlusConfiguredDays() {
        givenTermStartingOn(LocalDateTime.of(2026, 3, 2, 0, 0), 15);

        List<CalendarEvent> events = eventsFor(CalendarOwner.instructor(1L));

        assertThat(events).hasSize(1);
        CalendarEvent event = events.get(0);
        assertThat(event.type()).isEqualTo(CalendarEventType.DUE_DATE);
        assertThat(event.date()).isEqualTo(LocalDate.of(2026, 3, 17));
        assertThat(event.title()).isEqualTo("Plazo para configurar las evaluaciones de Anatomia");
        assertThat(event.subjectName()).isEqualTo("Anatomia");
        assertThat(event.sectionName()).isEqualTo("Comision A");
        assertThat(event.status()).isEqualTo(CalendarEventStatus.SCHEDULED);
        assertThat(event.id()).isEqualTo("evaluation-config-deadline-course-10");
    }

    @Test
    void studentDoesNotSeeTheDeadline() {
        givenTermStartingOn(LocalDateTime.of(2026, 3, 2, 0, 0), 15);

        assertThat(eventsFor(CalendarOwner.student(1L))).isEmpty();
    }

    @Test
    void deadlineOutsideTheRequestedRangeIsOmitted() {
        givenTermStartingOn(LocalDateTime.of(2026, 3, 2, 0, 0), 60);

        assertThat(eventsFor(CalendarOwner.instructor(1L))).isEmpty();
    }

    @Test
    void deadlineOnTheLastDayOfTheRangeIsIncluded() {
        givenTermStartingOn(LocalDateTime.of(2026, 3, 16, 0, 0), 15);

        assertThat(eventsFor(CalendarOwner.instructor(1L))).hasSize(1);
    }

    @Test
    void sectionWithoutTermStartIsOmitted() {
        givenTermStartingOn(null, 15);

        assertThat(eventsFor(CalendarOwner.instructor(1L))).isEmpty();
    }

    @Test
    void sectionWithoutTermIsOmitted() {
        when(termPeriodFinder.findPeriods(any())).thenReturn(Map.of());
        when(settingsReader.read()).thenReturn(settings(15));
        ActiveSectionView withoutTerm = new ActiveSectionView(SectionKind.COURSE, 11L, "B", "Anatomia", null);

        List<CalendarEvent> events = source.eventsFor(new CalendarQuery(CalendarOwner.instructor(1L), FROM, TO,
                List.of(withoutTerm), List.of()));

        assertThat(events).isEmpty();
    }
}
