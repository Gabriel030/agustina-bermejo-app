package com.red_escuela.backend.academicstructure.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public record PrerequisiteRequirements(RequirementType course, RequirementType exam, RequirementType promotion) {

    public static PrerequisiteRequirements of(RequirementType course, RequirementType exam, RequirementType promotion) {
        RequirementType examOrDefault = exam == null ? RequirementType.APPROVED : exam;
        RequirementType promotionOrDefault = promotion == null ? RequirementType.APPROVED : promotion;
        return new PrerequisiteRequirements(course, examOrDefault, promotionOrDefault);
    }

    public boolean isPromotionBelowCourse() {
        return !promotion.isAtLeastAsDemandingAs(course);
    }

    public RequirementType at(PrerequisiteMoment moment) {
        return switch (moment) {
            case COURSE -> course;
            case EXAM -> exam;
            case PROMOTION -> promotion;
        };
    }
}
