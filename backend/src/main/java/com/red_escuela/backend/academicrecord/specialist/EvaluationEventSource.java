package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarEventStatus;
import com.red_escuela.backend.academicrecord.dto.CalendarEventType;
import com.red_escuela.backend.academicrecord.dto.EvaluationLabels;
import com.red_escuela.backend.enrollment.api.ActiveSectionView;
import com.red_escuela.backend.evaluation.api.EvaluationDateView;
import com.red_escuela.backend.evaluation.api.SectionEvaluationDatesFinder;
import com.red_escuela.backend.evaluation.api.SectionEvaluationDatesView;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Component
public class EvaluationEventSource implements CalendarEventSource {

    public static final String FINAL_ID_PREFIX = "evaluation-" + EvaluationDateView.FINAL + "-";
    private static final String CALENDAR_LINK = "/alumno/calendario";

    private final SectionEvaluationDatesFinder datesFinder;

    public EvaluationEventSource(SectionEvaluationDatesFinder datesFinder) {
        this.datesFinder = datesFinder;
    }

    @Override
    public List<CalendarEvent> eventsFor(CalendarQuery query) {
        if (!query.owner().isStudent() || query.activeSections().isEmpty()) {
            return List.of();
        }
        Map<Long, SectionEvaluationDatesView> program = datesFinder.findPublishedOfProgramSections(idsOf(query, SectionKind.PROGRAM));
        Map<Long, SectionEvaluationDatesView> course = datesFinder.findPublishedOfCourseSections(idsOf(query, SectionKind.COURSE));
        return query.activeSections().stream()
                .flatMap(section -> {
                    SectionEvaluationDatesView view = (section.kind() == SectionKind.COURSE ? course : program).get(section.sectionId());
                    return view == null ? Stream.<CalendarEvent>empty() : view.dates().stream()
                            .filter(date -> date.date() != null
                                    && !date.date().isBefore(query.from()) && !date.date().isAfter(query.to()))
                            .map(date -> toEvent(section, date));
                })
                .toList();
    }

    private List<Long> idsOf(CalendarQuery query, SectionKind kind) {
        return query.activeSections().stream().filter(section -> section.kind() == kind)
                .map(ActiveSectionView::sectionId).distinct().toList();
    }

    private CalendarEvent toEvent(ActiveSectionView section, EvaluationDateView date) {
        String id = "evaluation-" + date.kind() + "-" + section.kind() + section.sectionId() + "-" + date.sequence();
        return new CalendarEvent(id, CalendarEventType.EVALUATION, date.date(), null, null, EvaluationLabels.of(date),
                section.subjectName(), section.sectionName(), null, CalendarEventStatus.SCHEDULED, null, CALENDAR_LINK);
    }
}
