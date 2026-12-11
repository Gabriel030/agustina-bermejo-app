package com.red_escuela.backend.enrollment.api;

public record EnrollmentHeader(Long enrollmentId, Long studentId, String studentDni, Long offeringId, String offeringName) {
}
