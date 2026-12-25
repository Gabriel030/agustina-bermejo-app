package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import java.util.List;

public record PrerequisiteRemovalPreviewResponse(
        Long prerequisiteId, Long planId, Long programSubjectId, String programSubjectName,
        Long prerequisiteProgramSubjectId, String prerequisiteSubjectName, RequirementType requirementType,
        List<AffectedPlan> affectedPlans) {

    public record AffectedPlan(Long planId, String planName, Integer versionNumber, Long mappingId) {
    }
}
