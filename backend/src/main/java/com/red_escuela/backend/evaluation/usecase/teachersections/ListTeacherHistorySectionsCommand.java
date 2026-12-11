package com.red_escuela.backend.evaluation.usecase.teachersections;

public record ListTeacherHistorySectionsCommand(Long instructorId, String query, int page, int size) {
}
