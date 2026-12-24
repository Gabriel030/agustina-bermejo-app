package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;

public record CourseworkAttempt(EnrollmentStatus status, boolean regularityExpired) {
}
