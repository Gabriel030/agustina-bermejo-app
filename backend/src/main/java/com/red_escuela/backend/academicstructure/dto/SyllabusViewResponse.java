package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record SyllabusViewResponse(
        @Schema(nullable = true) Long syllabusId, @Schema(nullable = true) String relation,
        @Schema(nullable = true) SyllabusOriginResponse origin, int sharedByCount,
        @Schema(nullable = true) SyllabusVersionResponse current, @Schema(nullable = true) SyllabusVersionResponse draft,
        List<SyllabusVersionSummaryResponse> versions) {

    public record SyllabusOriginResponse(String kind, Long id, String name) {
    }

    public static SyllabusViewResponse withoutSyllabus() {
        return new SyllabusViewResponse(null, null, null, 0, null, null, List.of());
    }
}
