package com.red_escuela.backend.academicstructure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.academicstructure.domain.PrerequisiteMoment;
import com.red_escuela.backend.academicstructure.domain.PrerequisiteRequirements;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.exception.InvalidPrerequisiteException;
import org.junit.jupiter.api.Test;

class PrerequisiteRequirementsResolverTest {

    @Test
    void givenNoExamNorPromotion_whenCreated_thenBothDefaultToApproved() {
        PrerequisiteRequirements requirements = PrerequisiteRequirementsResolver.resolve(RequirementType.PASSED_COURSEWORK, null, null);

        assertThat(requirements.at(PrerequisiteMoment.COURSE)).isEqualTo(RequirementType.PASSED_COURSEWORK);
        assertThat(requirements.at(PrerequisiteMoment.EXAM)).isEqualTo(RequirementType.APPROVED);
        assertThat(requirements.at(PrerequisiteMoment.PROMOTION)).isEqualTo(RequirementType.APPROVED);
    }

    @Test
    void givenPromotionBelowCourse_whenCreated_thenIsRejected() {
        assertThatThrownBy(() -> PrerequisiteRequirementsResolver.resolve(
                RequirementType.APPROVED, RequirementType.APPROVED, RequirementType.NOT_REQUIRED))
                .isInstanceOf(InvalidPrerequisiteException.class);
        assertThatThrownBy(() -> PrerequisiteRequirementsResolver.resolve(
                RequirementType.APPROVED, RequirementType.APPROVED, RequirementType.PASSED_COURSEWORK))
                .isInstanceOf(InvalidPrerequisiteException.class);
    }

    @Test
    void givenPromotionEqualOrAboveCourse_whenCreated_thenKeepsEachMoment() {
        PrerequisiteRequirements requirements = PrerequisiteRequirementsResolver.resolve(
                RequirementType.NOT_REQUIRED, RequirementType.PASSED_COURSEWORK, RequirementType.PASSED_COURSEWORK);

        assertThat(requirements.at(PrerequisiteMoment.EXAM)).isEqualTo(RequirementType.PASSED_COURSEWORK);
        assertThat(requirements.at(PrerequisiteMoment.PROMOTION)).isEqualTo(RequirementType.PASSED_COURSEWORK);
    }
}
