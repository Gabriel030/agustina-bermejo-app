package com.red_escuela.backend.evaluation.domain;

public record TeacherCurrentSectionsFilter(
        String query, String career, TeacherSectionPendingFilter pending, TeacherSectionSort sort) {
}
