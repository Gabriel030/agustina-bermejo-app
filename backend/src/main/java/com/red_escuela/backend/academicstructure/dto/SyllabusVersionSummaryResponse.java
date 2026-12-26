package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.SyllabusVersion;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record SyllabusVersionSummaryResponse(int number, String status, @Schema(nullable = true) LocalDateTime publishedAt) {

    public static SyllabusVersionSummaryResponse from(SyllabusVersion version) {
        return new SyllabusVersionSummaryResponse(version.getVersionNumber(), version.getStatus().name(),
                version.getPublishedAt());
    }
}
