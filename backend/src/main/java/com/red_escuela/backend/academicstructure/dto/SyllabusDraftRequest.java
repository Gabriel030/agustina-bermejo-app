package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.SyllabusContent;
import com.red_escuela.backend.academicstructure.domain.SyllabusReferenceKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SyllabusDraftRequest(
        @Size(max = 120) String formationGroup,
        @Min(0) @Max(1000) Integer formationOrder,
        @Size(max = 20000) String introduction,
        @Size(max = 20000) String professionalPractice,
        @Size(max = 20000) String evaluationReferences,
        @Size(max = 20000) String learningEnvironment,
        @Size(max = 20000) String teachingProfile,
        @Min(0) @Max(10000) Integer resolutionHours,
        @Min(0) @Max(100) Integer weeklyModules,
        @Size(max = 100) List<@NotBlank @Size(max = 2000) String> learningOutcomes,
        @Size(max = 100) List<@NotNull @Valid SyllabusUnitRequest> units,
        @Size(max = 200) List<@NotNull @Valid SyllabusReferenceRequest> references) {

    public record SyllabusUnitRequest(
            @Size(max = 300) String title,
            @Size(max = 20000) String content,
            @Size(max = 100) List<@NotBlank @Size(max = 2000) String> topics) {
    }

    public record SyllabusReferenceRequest(@NotNull SyllabusReferenceKind kind, @NotBlank @Size(max = 2000) String text) {
    }

    public SyllabusContent toContent() {
        List<SyllabusContent.Unit> unitContents = units == null ? List.of() : units.stream()
                .map(unit -> new SyllabusContent.Unit(unit.title(), unit.content(), unit.topics())).toList();
        List<SyllabusContent.Reference> referenceContents = references == null ? List.of() : references.stream()
                .map(reference -> new SyllabusContent.Reference(reference.kind(), reference.text())).toList();
        return new SyllabusContent(formationGroup, formationOrder, introduction, professionalPractice, evaluationReferences,
                learningEnvironment, teachingProfile, resolutionHours, weeklyModules, learningOutcomes, unitContents,
                referenceContents);
    }
}
