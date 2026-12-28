package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.List;

public enum PlanMappingStatus {
    DRAFT,
    SUBMITTED,
    PUBLISHED,
    SUPERSEDED;

    public static List<PlanMappingStatus> openDraftStatuses() {
        return List.of(DRAFT, SUBMITTED);
    }
}
