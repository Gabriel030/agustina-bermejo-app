package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CurrentCurriculumPlanProvider;
import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.domain.PlanEditMode;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectCorequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProgramSubjectCorrectionModeTest {

    private ProgramSubjectRepository programSubjectRepository;
    private ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private CurriculumPlanRepository curriculumPlanRepository;
    private ProgramSubjectService service;
    private Program program;
    private CurriculumPlan plan;

    @BeforeEach
    void setUp() {
        programSubjectRepository = Mockito.mock(ProgramSubjectRepository.class);
        prerequisiteRepository = Mockito.mock(ProgramSubjectPrerequisiteRepository.class);
        curriculumPlanRepository = Mockito.mock(CurriculumPlanRepository.class);
        CurriculumPlanEnrollmentActivityPort enrollmentActivityPort = Mockito.mock(CurriculumPlanEnrollmentActivityPort.class);
        program = Program.builder().id(1L).name("Enfermería").totalYears(3).build();
        plan = CurriculumPlan.builder().id(5L).program(program).versionNumber(1).name("Plan")
                .status(CurriculumPlanStatus.ACTIVE).validFrom(LocalDate.of(2020, 3, 1)).build();
        when(enrollmentActivityPort.hasEnrolledStudentsInPlan(5L)).thenReturn(true);
        when(curriculumPlanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(plan));
        service = new ProgramSubjectService(programSubjectRepository, Mockito.mock(ProgramRepository.class),
                Mockito.mock(SubjectRepository.class), Mockito.mock(ElectiveGroupRepository.class),
                Mockito.mock(ProgramElectiveGroupRepository.class), prerequisiteRepository,
                Mockito.mock(ProgramSubjectCorequisiteRepository.class), curriculumPlanRepository,
                Mockito.mock(CurrentCurriculumPlanProvider.class),
                new CurriculumPlanEditPolicy(enrollmentActivityPort, curriculumPlanRepository),
                Mockito.mock(PrerequisiteHistoryRecorder.class));
    }

    private ProgramSubject entry(long id) {
        ProgramSubject entry = new ProgramSubject();
        entry.setId(id);
        entry.setProgram(program);
        entry.setPlan(plan);
        when(programSubjectRepository.findById(id)).thenReturn(Optional.of(entry));
        when(programSubjectRepository.save(entry)).thenReturn(entry);
        return entry;
    }

    @Test
    void givenPlanWithEnrolledStudents_whenCorrectionModeUpdatesCredits_thenCreditsChange() {
        ProgramSubject entry = entry(10L);

        service.update(10L, new UpdateProgramSubjectRequest(null, null, 12, null, null, null), PlanEditMode.CORRECTION);

        assertThat(entry.getCredits()).isEqualTo(12);
    }

    @Test
    void givenPlanWithEnrolledStudents_whenCorrectionModeRemovesPrerequisite_thenItIsDeleted() {
        ProgramSubject entry = entry(10L);
        ProgramSubjectPrerequisite prerequisite = new ProgramSubjectPrerequisite();
        prerequisite.setProgramSubject(entry);
        when(prerequisiteRepository.findById(7L)).thenReturn(Optional.of(prerequisite));

        service.removePrerequisite(7L, PlanEditMode.CORRECTION);

        verify(prerequisiteRepository).delete(prerequisite);
    }
}
