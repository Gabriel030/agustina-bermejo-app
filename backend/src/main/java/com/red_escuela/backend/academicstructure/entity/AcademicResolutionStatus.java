package com.red_escuela.backend.academicstructure.entity;

import java.util.Collection;

public enum AcademicResolutionStatus {
    DRAFT,
    CURRENT,
    SUPERSEDED;

    public static AcademicResolutionStatus derivedFrom(Collection<CurriculumPlanStatus> planStatuses) {
        if (planStatuses.contains(CurriculumPlanStatus.ACTIVE)) {
            return CURRENT;
        }
        if (!planStatuses.isEmpty() && planStatuses.stream().allMatch(status -> status == CurriculumPlanStatus.EXPIRED)) {
            return SUPERSEDED;
        }
        return DRAFT;
    }
}
