package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.SyllabusVersion;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

public record SyllabusVersionResponse(
        Long id, int number, String status, @Schema(nullable = true) LocalDateTime publishedAt,
        @Schema(nullable = true) String formationGroup, @Schema(nullable = true) Integer formationOrder,
        @Schema(nullable = true) String introduction, @Schema(nullable = true) String professionalPractice,
        @Schema(nullable = true) String evaluationReferences, @Schema(nullable = true) String learningEnvironment,
        @Schema(nullable = true) String teachingProfile, @Schema(nullable = true) Integer resolutionHours,
        @Schema(nullable = true) Integer weeklyModules, List<String> learningOutcomes, List<SyllabusUnitResponse> units,
        List<SyllabusReferenceResponse> references, LocalDateTime updatedAt) {

    public record SyllabusUnitResponse(String title, @Schema(nullable = true) String content, List<String> topics) {
    }

    public record SyllabusReferenceResponse(String kind, String text) {
    }

    public static SyllabusVersionResponse from(SyllabusVersion version) {
        List<String> outcomes = version.getLearningOutcomes().stream().map(outcome -> outcome.getText()).toList();
        List<SyllabusUnitResponse> units = version.getUnits().stream().map(unit -> new SyllabusUnitResponse(unit.getTitle(),
                unit.getContent(), unit.getTopics().stream().map(topic -> topic.getText()).toList())).toList();
        List<SyllabusReferenceResponse> references = version.getReferences().stream()
                .map(reference -> new SyllabusReferenceResponse(reference.getKind().name(), reference.getText())).toList();
        return new SyllabusVersionResponse(version.getId(), version.getVersionNumber(), version.getStatus().name(),
                version.getPublishedAt(), version.getFormationGroup(), version.getFormationOrder(), version.getIntroduction(),
                version.getProfessionalPractice(), version.getEvaluationReferences(), version.getLearningEnvironment(),
                version.getTeachingProfile(), version.getResolutionHours(), version.getWeeklyModules(), outcomes, units,
                references, version.getUpdatedAt());
    }
}
