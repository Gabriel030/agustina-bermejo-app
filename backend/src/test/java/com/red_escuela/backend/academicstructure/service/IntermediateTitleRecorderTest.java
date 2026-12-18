package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanLockedException;
import com.red_escuela.backend.academicstructure.dto.SaveIntermediateTitleRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.exception.IntermediateTitleSubjectOutsidePlanException;
import com.red_escuela.backend.academicstructure.exception.IntermediateTitleWithoutRequirementsException;
import com.red_escuela.backend.academicstructure.exception.InvalidIntermediateTitleValidityException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IntermediateTitleRecorderTest {

    private CurriculumPlanRepository curriculumPlanRepository;
    private CurriculumPlanIntermediateTitleRepository titleRepository;
    private ProgramSubjectRepository programSubjectRepository;
    private CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;
    private IntermediateTitleRecorder recorder;
    private CurriculumPlan plan;

    @BeforeEach
    void setUp() {
        curriculumPlanRepository = Mockito.mock(CurriculumPlanRepository.class);
        titleRepository = Mockito.mock(CurriculumPlanIntermediateTitleRepository.class);
        programSubjectRepository = Mockito.mock(ProgramSubjectRepository.class);
        enrollmentActivityPort = Mockito.mock(CurriculumPlanEnrollmentActivityPort.class);
        Program program = Program.builder().id(1L).name("Enfermería").totalYears(3).build();
        plan = CurriculumPlan.builder().id(5L).program(program).versionNumber(1).name("Plan v1")
                .status(CurriculumPlanStatus.ACTIVE).validFrom(LocalDate.of(2020, 3, 1)).build();
        when(curriculumPlanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(plan));
        when(programSubjectRepository.findActiveByPlanId(5L)).thenReturn(List.of(entry(10L), entry(11L)));
        when(titleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        recorder = new IntermediateTitleRecorder(new CurriculumPlanEditPolicy(enrollmentActivityPort, curriculumPlanRepository),
                titleRepository, programSubjectRepository,
                Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC));
    }

    private ProgramSubject entry(long id) {
        ProgramSubject entry = new ProgramSubject();
        entry.setId(id);
        return entry;
    }

    private SaveIntermediateTitleRequest request(LocalDate validTo, Integer minCredits, Long... subjectIds) {
        return new SaveIntermediateTitleRequest("Técnico", LocalDate.of(2026, 3, 1), validTo, minCredits, null,
                List.of(subjectIds));
    }

    @Test
    void subjectOutsideThePlanIsRejectedAndNothingIsSaved() {
        assertThatThrownBy(() -> recorder.create(5L, request(null, null, 10L, 99L)))
                .isInstanceOf(IntermediateTitleSubjectOutsidePlanException.class)
                .hasMessageContaining("99");
        verify(titleRepository, never()).save(any());
    }

    @Test
    void validityEndingBeforeItStartsIsRejected() {
        assertThatThrownBy(() -> recorder.create(5L, request(LocalDate.of(2026, 2, 28), null, 10L)))
                .isInstanceOf(InvalidIntermediateTitleValidityException.class);
        verify(titleRepository, never()).save(any());
    }

    @Test
    void titleWithoutSubjectsNorCreditsIsRejected() {
        assertThatThrownBy(() -> recorder.create(5L, request(null, null)))
                .isInstanceOf(IntermediateTitleWithoutRequirementsException.class);
    }

    @Test
    void creditsOnlyTitleIsAccepted() {
        recorder.create(5L, request(null, 20));

        verify(titleRepository).save(any(CurriculumPlanIntermediateTitle.class));
    }

    @Test
    void activePlanWithEnrolledStudentsRejectsCreatingEditingAndDeactivating() {
        when(enrollmentActivityPort.hasEnrolledStudentsInPlan(5L)).thenReturn(true);

        assertThatThrownBy(() -> recorder.create(5L, request(null, null, 10L)))
                .isInstanceOf(CurriculumPlanLockedException.class);
        assertThatThrownBy(() -> recorder.update(5L, 1L, request(null, null, 10L)))
                .isInstanceOf(CurriculumPlanLockedException.class);
        assertThatThrownBy(() -> recorder.deactivate(5L, 1L)).isInstanceOf(CurriculumPlanLockedException.class);
        verify(titleRepository, never()).save(any());
    }

    @Test
    void draftPlanAcceptsTitlesEvenWhenTheProgramHasStudents() {
        plan.setStatus(CurriculumPlanStatus.DRAFT);
        when(enrollmentActivityPort.hasEnrolledStudentsInPlan(5L)).thenReturn(true);

        recorder.create(5L, request(null, null, 10L, 11L));

        verify(titleRepository).save(any(CurriculumPlanIntermediateTitle.class));
    }

    @Test
    void updateRedefinesTheTitleAndDeactivateRetiresIt() {
        CurriculumPlanIntermediateTitle title = CurriculumPlanIntermediateTitle.define(plan, "Viejo",
                LocalDate.of(2025, 1, 1), null, null, null, java.util.Set.of(10L), java.time.LocalDateTime.of(2026, 1, 1, 0, 0));
        when(titleRepository.findByIdAndPlanIdAndActiveTrue(1L, 5L)).thenReturn(Optional.of(title));

        recorder.update(5L, 1L, request(null, 8, 11L));
        assertThat(title.getName()).isEqualTo("Técnico");
        assertThat(title.getMinCredits()).isEqualTo(8);
        assertThat(title.getProgramSubjectIds()).containsExactly(11L);

        recorder.deactivate(5L, 1L);
        assertThat(title.isActive()).isFalse();
    }
}
