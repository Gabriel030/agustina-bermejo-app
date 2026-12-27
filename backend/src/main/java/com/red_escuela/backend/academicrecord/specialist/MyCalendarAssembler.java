package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarOwner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Component
public class MyCalendarAssembler {

    private final StudentCalendarProvider studentCalendarProvider;
    private final InstructorCalendarProvider instructorCalendarProvider;

    public MyCalendarAssembler(StudentCalendarProvider studentCalendarProvider,
                               InstructorCalendarProvider instructorCalendarProvider) {
        this.studentCalendarProvider = studentCalendarProvider;
        this.instructorCalendarProvider = instructorCalendarProvider;
    }

    public StudentCalendar assemble(CalendarOwner owner, LocalDate from, LocalDate to) {
        if (!owner.isInstructor()) {
            return studentCalendarProvider.calendarOf(owner.studentId(), from, to);
        }
        StudentCalendar instructorCalendar = instructorCalendarProvider.calendarOf(owner.instructorId(), from, to);
        if (!owner.isStudent()) {
            return instructorCalendar;
        }
        StudentCalendar studentCalendar = studentCalendarProvider.calendarOf(owner.studentId(), from, to);
        return merge(studentCalendar, instructorCalendar);
    }

    private StudentCalendar merge(StudentCalendar studentCalendar, StudentCalendar instructorCalendar) {
        Map<String, CalendarEvent> eventsById = new LinkedHashMap<>();
        Stream.concat(studentCalendar.events().stream(), instructorCalendar.events().stream())
                .forEach(event -> eventsById.putIfAbsent(event.id(), event));
        Collection<CalendarEvent> distinctEvents = eventsById.values();
        List<CalendarEvent> events = new ArrayList<>(distinctEvents);
        events.sort(StudentCalendarProvider.EVENT_ORDER);
        boolean hasActiveEnrollments = studentCalendar.hasActiveEnrollments() || instructorCalendar.hasActiveEnrollments();
        return new StudentCalendar(hasActiveEnrollments, events);
    }
}
