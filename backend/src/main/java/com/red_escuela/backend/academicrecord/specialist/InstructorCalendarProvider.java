package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarOwner;
import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.academicstructure.api.InstructorActiveSectionsFinder;
import com.red_escuela.backend.academicstructure.api.InstructorSectionView;
import com.red_escuela.backend.enrollment.api.ActiveSectionView;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class InstructorCalendarProvider {

    private final InstructorActiveSectionsFinder activeSectionsFinder;
    private final HolidayFinder holidayFinder;
    private final List<CalendarEventSource> sources;
    private final Clock clock;

    public InstructorCalendarProvider(InstructorActiveSectionsFinder activeSectionsFinder, HolidayFinder holidayFinder,
                                      List<CalendarEventSource> sources, Clock clock) {
        this.activeSectionsFinder = activeSectionsFinder;
        this.holidayFinder = holidayFinder;
        this.sources = sources;
        this.clock = clock;
    }

    public StudentCalendar calendarOf(Long instructorId, LocalDate from, LocalDate to) {
        List<ActiveSectionView> teachingSections = activeSectionsFinder
                .findCalendarSectionsOfInstructor(instructorId, LocalDateTime.now(clock)).stream()
                .map(this::toActiveSection)
                .toList();
        CalendarQuery query = new CalendarQuery(CalendarOwner.instructor(instructorId), from, to, teachingSections,
                holidayFinder.findBetween(from, to));
        List<CalendarEvent> events = sources.stream().flatMap(source -> source.eventsFor(query).stream()).toList();
        return new StudentCalendar(!teachingSections.isEmpty(), events);
    }

    private ActiveSectionView toActiveSection(InstructorSectionView section) {
        return new ActiveSectionView(section.kind(), section.sectionId(), section.sectionName(), section.subjectName(),
                section.termId());
    }
}
