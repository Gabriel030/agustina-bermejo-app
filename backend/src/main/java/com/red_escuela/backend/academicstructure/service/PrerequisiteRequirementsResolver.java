package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.PrerequisiteRequirements;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.exception.InvalidPrerequisiteException;

final class PrerequisiteRequirementsResolver {

    private PrerequisiteRequirementsResolver() {
    }

    static PrerequisiteRequirements resolve(RequirementType course, RequirementType exam, RequirementType promotion) {
        PrerequisiteRequirements requirements = PrerequisiteRequirements.of(course, exam, promotion);
        if (requirements.isPromotionBelowCourse()) {
            throw new InvalidPrerequisiteException("Para promocionar no se puede exigir menos que para cursar");
        }
        return requirements;
    }
}
