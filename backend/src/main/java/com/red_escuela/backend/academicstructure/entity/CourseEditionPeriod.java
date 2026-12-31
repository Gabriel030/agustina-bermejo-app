package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class CourseEditionPeriod {

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "registration_start")
    private LocalDateTime registrationStart;

    @Column(name = "registration_end")
    private LocalDateTime registrationEnd;

    boolean isRegistrationOpenAt(LocalDateTime moment) {
        return (registrationStart == null || !moment.isBefore(registrationStart))
                && (registrationEnd == null || !moment.isAfter(registrationEnd));
    }

    boolean hasRegistrationWindow(LocalDateTime start, LocalDateTime end) {
        return Objects.equals(registrationStart, start) && Objects.equals(registrationEnd, end);
    }

    CourseEditionPeriod withRegistrationWindow(LocalDateTime start, LocalDateTime end) {
        return new CourseEditionPeriod(startDate, endDate, start, end);
    }
}
