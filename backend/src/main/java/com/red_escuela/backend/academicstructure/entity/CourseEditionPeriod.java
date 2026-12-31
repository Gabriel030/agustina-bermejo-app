package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.exception.InvalidCourseEditionDatesException;
import com.red_escuela.backend.academicstructure.exception.InvalidRegistrationWindowException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CourseEditionPeriod {

    private static final int DEFAULT_REGISTRATION_DAYS_AFTER_START = 28;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "registration_start")
    private LocalDateTime registrationStart;

    @Column(name = "registration_end")
    private LocalDateTime registrationEnd;

    public static CourseEditionPeriod resolve(LocalDate requestedStart, LocalDate requestedEnd,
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
