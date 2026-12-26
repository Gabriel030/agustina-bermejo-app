package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.academicstructure.domain.SyllabusReferenceKind;
import java.util.List;

public record SyllabusContent(
        String formationGroup, Integer formationOrder, String introduction, String professionalPractice,
        String evaluationReferences, String learningEnvironment, String teachingProfile, Integer resolutionHours,
        Integer weeklyModules, List<String> learningOutcomes, List<Unit> units, List<Reference> references) {

    public SyllabusContent {
        learningOutcomes = learningOutcomes == null ? List.of() : List.copyOf(learningOutcomes);
        units = units == null ? List.of() : List.copyOf(units);
        references = references == null ? List.of() : List.copyOf(references);
    }

    public static SyllabusContent empty() {
        return new SyllabusContent(null, null, null, null, null, null, null, null, null, List.of(), List.of(), List.of());
    }

    public record Unit(String title, String content, List<String> topics) {
        public Unit {
            topics = topics == null ? List.of() : List.copyOf(topics);
        }
    }

    public record Reference(SyllabusReferenceKind kind, String text) {
    }
}
