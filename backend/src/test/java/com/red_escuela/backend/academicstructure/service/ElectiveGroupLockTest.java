package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.domain.PlanEditMode;
import com.red_escuela.backend.academicstructure.dto.AssignElectiveGroupRequest;
import com.red_escuela.backend.academicstructure.entity.ElectiveGroup;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramElectiveGroup;
import com.red_escuela.backend.academicstructure.exception.ElectiveRangeLockedException;
import com.red_escuela.backend.academicstructure.repository.ElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ElectiveGroupLockTest {

    private static final Long PROGRAM_ID = 3L;
    private static final Long GROUP_ID = 8L;

    private CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;
    private ProgramElectiveGroupRepository programElectiveGroupRepository;
    private ElectiveGroupService service;

    @BeforeEach
    void setUp() {
        enrollmentActivityPort = Mockito.mock(CurriculumPlanEnrollmentActivityPort.class);
        programElectiveGroupRepository = Mockito.mock(ProgramElectiveGroupRepository.class);
        ProgramRepository programRepository = Mockito.mock(ProgramRepository.class);
        ElectiveGroupRepository electiveGroupRepository = Mockito.mock(ElectiveGroupRepository.class);
        when(programRepository.findById(PROGRAM_ID)).thenReturn(Optional.of(new Program()));
        when(electiveGroupRepository.findById(GROUP_ID)).thenReturn(Optional.of(new ElectiveGroup()));
        when(programElectiveGroupRepository.findByProgramIdAndElectiveGroupId(PROGRAM_ID, GROUP_ID))
                .thenReturn(Optional.of(new ProgramElectiveGroup()));
        when(programElectiveGroupRepository.save(any(ProgramElectiveGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service = new ElectiveGroupService(electiveGroupRepository, programElectiveGroupRepository, programRepository,
                Mockito.mock(ProgramSubjectRepository.class), enrollmentActivityPort);
    }

    private static AssignElectiveGroupRequest range(int minRequired, int maxAllowed) {
        return new AssignElectiveGroupRequest(GROUP_ID, minRequired, maxAllowed);
    }

    @Test
    void givenProgramWithoutStudents_whenAssigningRange_thenRangeIsSaved() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(0);

        ProgramElectiveGroup saved = service.assignToProgram(PROGRAM_ID, range(1, 3));

        assertThat(saved.getMinRequired()).isEqualTo(1);
        assertThat(saved.getMaxAllowed()).isEqualTo(3);
    }

    @Test
    void givenProgramWithStudents_whenAssigningRangeDirectly_thenItIsLocked() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(12);

        assertThatThrownBy(() -> service.assignToProgram(PROGRAM_ID, range(1, 3)))
                .isInstanceOf(ElectiveRangeLockedException.class)
                .hasMessageContaining("12 alumnos");
    }

    @Test
    void givenProgramWithStudents_whenAssigningRangeAsCorrection_thenRangeIsSaved() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(12);

        ProgramElectiveGroup saved = service.assignToProgram(PROGRAM_ID, range(2, 4), PlanEditMode.CORRECTION);

        assertThat(saved.getMinRequired()).isEqualTo(2);
        assertThat(saved.getMaxAllowed()).isEqualTo(4);
    }

    @Test
    void givenProgramWithStudents_whenRemovingGroup_thenItIsLocked() {
        when(enrollmentActivityPort.countEnrolledStudentsInProgram(PROGRAM_ID)).thenReturn(1);

        assertThatThrownBy(() -> service.removeFromProgram(PROGRAM_ID, GROUP_ID))
                .isInstanceOf(ElectiveRangeLockedException.class);
    }
}
