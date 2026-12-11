package com.red_escuela.backend.evaluation.dto;

import java.util.List;

public record TeacherCurrentSectionsPageResponse(
        List<TeacherCurrentSectionRowResponse> items, int page, int size, long totalElements,
        TeacherSectionsSummaryResponse summary) {
}
