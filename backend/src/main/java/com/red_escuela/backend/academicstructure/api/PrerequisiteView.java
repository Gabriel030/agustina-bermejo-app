package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.PrerequisiteMoment;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.modulith.NamedInterface;

@NamedInterface("api")
public record PrerequisiteView(Long prerequisiteSubjectId, String prerequisiteSubjectName,
                               RequirementType requirementType, String prerequisiteSubjectCode, Grade minGrade,
                               RequirementType examRequirementType, RequirementType promotionRequirementType) {

    public PrerequisiteView(Long prerequisiteSubjectId, String prerequisiteSubjectName,
                            RequirementType requirementType, String prerequisiteSubjectCode, Grade minGrade) {
        this(prerequisiteSubjectId, prerequisiteSubjectName, requirementType, prerequisiteSubjectCode, minGrade,
                RequirementType.APPROVED, RequirementType.APPROVED);
    }

    public RequirementType requirementAt(PrerequisiteMoment moment) {
        return switch (moment) {
            case COURSE -> requirementType;
            case EXAM -> examRequirementType;
            case PROMOTION -> promotionRequirementType;
        };
    }
}
