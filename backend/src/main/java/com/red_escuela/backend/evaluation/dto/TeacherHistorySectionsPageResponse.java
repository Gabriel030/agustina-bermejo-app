package com.red_escuela.backend.evaluation.dto;

import java.util.List;

public record TeacherHistorySectionsPageResponse(
        List<TeacherHistorySectionRowResponse> items, int page, int size, long totalElements,
        TeacherSectionsSummaryResponse summary) {
}
