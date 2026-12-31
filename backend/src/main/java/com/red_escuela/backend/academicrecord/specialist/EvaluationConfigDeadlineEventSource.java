package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.api.SectionTermEndFinder;
import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarEventStatus;
import com.red_escuela.backend.academicrecord.dto.CalendarEventType;
import com.red_escuela.backend.academicstructure.api.TermPeriodFinder;
import com.red_escuela.backend.academicstructure.api.TermPeriodView;
import com.red_escuela.backend.enrollment.api.ActiveSectionView;
import com.red_escuela.backend.identity.api.InstitutionAcademicSettingsReader;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class EvaluationConfigDeadlineEventSource implements CalendarEventSource {

    private final TermPeriodFinder termPeriodFinder;
    private final SectionTermEndFinder sectionTermEndFinder;
    private final InstitutionAcademicSettingsReader settingsReader;

    public EvaluationConfigDeadlineEventSource(TermPeriodFinder termPeriodFinder, SectionTermEndFinder sectionTermEndFinder,
                                               InstitutionAcademicSettingsReader settingsReader) {
        this.termPeriodFinder = termPeriodFinder;
        this.sectionTermEndFinder = sectionTermEndFinder;
        this.settingsReader = settingsReader;
    }

    @Override
    public List<CalendarEvent> eventsFor(CalendarQuery query) {
        if (!query.owner().isInstructor() || query.activeSections().isEmpty()) {
            return List.of();
        }
        Set<Long> termIds = query.activeSections().stream().map(ActiveSectionView::termId)
                .filter(termId -> termId != null).collect(Collectors.toSet());
        Map<Long, TermPeriodView> periods = termPeriodFinder.findPeriods(termIds);
        int dueDays = settingsReader.read().evaluationConfigDueDays();
        List<CalendarEvent> events = new ArrayList<>();
        Map<Long, TermPeriodView> coursePeriods = sectionTermEndFinder.findCourseSectionPeriods(query.activeSections().stream()
                .filter(section -> section.kind() == SectionKind.COURSE).map(ActiveSectionView::sectionId).toList());
        for (ActiveSectionView section : query.activeSections()) {
            deadlineOf(section, periods, coursePeriods, dueDays)
                    .filter(deadline -> !deadline.isBefore(query.from()) && !deadline.isAfter(query.to()))
                    .map(deadline -> toEvent(section, deadline))
                    .ifPresent(events::add);
        }
        return events;
    }

    private Optional<LocalDate> deadlineOf(ActiveSectionView section, Map<Long, TermPeriodView> periods,
                                           Map<Long, TermPeriodView> coursePeriods, int dueDays) {
        TermPeriodView period = section.kind() == SectionKind.COURSE ? coursePeriods.get(section.sectionId())
                : section.termId() == null ? null : periods.get(section.termId());
        if (period == null || period.startDate() == null) {
            return Optional.empty();
        }
        return Optional.of(period.startDate().toLocalDate().plusDays(dueDays));
    }

    private CalendarEvent toEvent(ActiveSectionView section, LocalDate deadline) {
        String id = "evaluation-config-deadline-" + section.kind().name().toLowerCase() + "-" + section.sectionId();
        String title = "Plazo para configurar las evaluaciones de " + section.subjectName();
        return new CalendarEvent(id, CalendarEventType.DUE_DATE, deadline, null, null, title, section.subjectName(),
                section.sectionName(), null, CalendarEventStatus.SCHEDULED, null, null);
    }
}
