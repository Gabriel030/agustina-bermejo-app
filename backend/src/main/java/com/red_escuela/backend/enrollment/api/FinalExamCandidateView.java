package com.red_escuela.backend.enrollment.api;

public record FinalExamCandidateView(
        Long enrollmentId,
        Long personId,
        String name,
        String lastname,
        String dni,
        String titleName) {
}
