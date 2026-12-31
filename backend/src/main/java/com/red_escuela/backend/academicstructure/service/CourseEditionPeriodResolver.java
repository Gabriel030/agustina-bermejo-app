package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.InvalidCourseEditionDatesException;
import com.red_escuela.backend.academicstructure.exception.InvalidRegistrationWindowException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

final class CourseEditionPeriodResolver {

    private static final int DEFAULT_REGISTRATION_DAYS_AFTER_START = 28;

    private CourseEditionPeriodResolver() {
    }

    static CourseEditionPeriod resolve(LocalDate requestedStart, LocalDate requestedEnd,
                                              LocalDateTime requestedRegistrationStart,
                                              LocalDateTime requestedRegistrationEnd,
                                              Course course, Term term) {
        var start = requestedStart != null ? requestedStart : dateOf(term.getStartDate());
        var end = requestedEnd != null ? requestedEnd : defaultEnd(requestedStart, course, term);
        if (start != null && end != null && end.isBefore(start)) {
            throw new InvalidCourseEditionDatesException();
        }
        var opens = requestedRegistrationStart;
        var closes = requestedRegistrationEnd;
        if (requestedStart != null) {
            closes = closes != null ? closes
                    : requestedStart.plusDays(DEFAULT_REGISTRATION_DAYS_AFTER_START).atTime(LocalTime.of(23, 59, 59));
        } else {
            opens = opens != null ? opens : course.getRegistrationStart();
            closes = closes != null ? closes : course.getRegistrationEnd();
        }
        if (opens != null && closes != null && closes.isBefore(opens)) {
            if (requestedRegistrationStart != null || requestedRegistrationEnd != null) {
                throw new InvalidRegistrationWindowException(opens, closes);
            }
            opens = null;
            closes = null;
        }
        return new CourseEditionPeriod(start, end, opens, closes);
    }

    private static LocalDate defaultEnd(LocalDate requestedStart, Course course, Term term) {
        if (requestedStart != null && course.getDurationMonths() != null) {
            return requestedStart.plusMonths(course.getDurationMonths()).minusDays(1);
        }
        return dateOf(term.getEndDate());
    }

    private static LocalDate dateOf(LocalDateTime moment) {
        return moment == null ? null : moment.toLocalDate();
    }
}
