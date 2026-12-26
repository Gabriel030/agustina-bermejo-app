package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteHistoryAction;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteRelationKind;
import com.red_escuela.backend.academicstructure.entity.PrerequisiteHistoryEntry;
import java.time.LocalDateTime;

public record PrerequisiteHistoryEntryResponse(
        Long id, Long planId, Long programSubjectId, String programSubjectName,
        Long prerequisiteProgramSubjectId, String prerequisiteSubjectName,
        PrerequisiteRelationKind relationKind, RequirementType requirementType,
        RequirementType examRequirementType, RequirementType promotionRequirementType,
        PrerequisiteHistoryAction action, Long actorPersonId, String actorName, LocalDateTime occurredAt) {

    public static PrerequisiteHistoryEntryResponse from(PrerequisiteHistoryEntry entry, String actorName) {
        return new PrerequisiteHistoryEntryResponse(entry.getId(), entry.getPlanId(), entry.getProgramSubjectId(),
                entry.getTargetSubjectName(), entry.getPrerequisiteProgramSubjectId(),
                entry.getPrerequisiteSubjectName(), entry.getRelationKind(), entry.getRequirementType(),
                entry.getExamRequirementType(), entry.getPromotionRequirementType(),
                entry.getAction(), entry.getActorPersonId(), actorName, entry.getOccurredAt());
    }
}
