package com.red_escuela.backend.attendance.usecase.reinstatement;

public record ReinstateEnrollmentCommand(Long enrollmentId, String reason) {
}
