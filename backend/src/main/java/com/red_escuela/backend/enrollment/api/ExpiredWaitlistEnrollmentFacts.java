package com.red_escuela.backend.enrollment.api;

import java.util.Objects;

public record ExpiredWaitlistEnrollmentFacts(Long studentId, Long courseEnrollmentId, String courseName) {

    public ExpiredWaitlistEnrollmentFacts {
        Objects.requireNonNull(studentId, "studentId");
        Objects.requireNonNull(courseEnrollmentId, "courseEnrollmentId");
        Objects.requireNonNull(courseName, "courseName");
    }
}
