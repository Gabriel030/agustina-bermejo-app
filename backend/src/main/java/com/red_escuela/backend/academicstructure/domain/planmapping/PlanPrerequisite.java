package com.red_escuela.backend.academicstructure.domain.planmapping;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.shared.domain.Grade;

public record PlanPrerequisite(Long subjectId, RequirementType requirementType, Grade minGrade) {
}
