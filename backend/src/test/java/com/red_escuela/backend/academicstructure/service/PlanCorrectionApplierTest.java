package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.exception.PlanCorrectionInvalidException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectCorequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class PlanCorrectionApplierTest {

    private ProgramSubjectRepository programSubjectRepository;
    private PlanCorrectionApplier applier;

    @BeforeEach
    void setUp() {
        programSubjectRepository = Mockito.mock(ProgramSubjectRepository.class);
        applier = new PlanCorrectionApplier(Mockito.mock(ProgramSubjectService.class), programSubjectRepository,
                Mockito.mock(ProgramSubjectPrerequisiteRepository.class),
                Mockito.mock(ProgramSubjectCorequisiteRepository.class), Mockito.mock(ElectiveGroupService.class),
                Mockito.mock(ProgramElectiveGroupRepository.class), Mockito.mock(CurriculumPlanRepository.class));
    }

    private static PlanCorrectionRequest deactivate(Long targetId) {
        return new PlanCorrectionRequest(PlanCorrectionType.DEACTIVATE_SUBJECT, targetId, null, null, null, null, null,
                null, null, null, null, null);
    }

    @Test
    void givenSubjectOfAnotherPlan_whenApplyingCorrection_thenItIsRejected() {
        CurriculumPlan otherPlan = CurriculumPlan.builder().id(99L).build();
        ProgramSubject subject = new ProgramSubject();
        subject.setId(10L);
        subject.setPlan(otherPlan);
        when(programSubjectRepository.findById(10L)).thenReturn(Optional.of(subject));

        assertThatThrownBy(() -> applier.apply(5L, deactivate(10L)))
                .isInstanceOf(PlanCorrectionInvalidException.class)
                .hasMessageContaining("no pertenece al plan");
    }

    @Test
    void givenCorrectionWithoutTarget_whenApplying_thenItIsRejectedNamingTheField() {
        assertThatThrownBy(() -> applier.apply(5L, deactivate(null)))
                .isInstanceOf(PlanCorrectionInvalidException.class)
                .hasMessageContaining("targetId");
    }

    @Test
    void givenElectiveRangeWithoutMinimum_whenApplying_thenItIsRejectedNamingTheField() {
        PlanCorrectionRequest request = new PlanCorrectionRequest(PlanCorrectionType.UPDATE_ELECTIVE_RANGE, 7L, null,
                null, null, null, null, null, null, 3, null, null);

        assertThatThrownBy(() -> applier.apply(5L, request))
                .isInstanceOf(PlanCorrectionInvalidException.class)
                .hasMessageContaining("minRequired");
    }
}
