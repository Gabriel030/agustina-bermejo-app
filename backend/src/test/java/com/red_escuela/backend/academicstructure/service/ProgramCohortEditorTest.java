package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.api.ProgramCohortNotFoundException;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramCohortRequest;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.exception.ProgramCohortHasEnrollmentsException;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProgramCohortEditorTest {

    private static final Long COHORT_ID = 4L;
    private static final UpdateProgramCohortRequest NEW_DATES = new UpdateProgramCohortRequest(
            LocalDate.of(2027, 1, 10), LocalDate.of(2027, 2, 10), LocalDate.of(2027, 3, 15));

    private ProgramCohortRepository cohortRepository;
    private CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;
    private ProgramCohortEditor editor;
    private ProgramCohort cohort;

    @BeforeEach
    void setUp() {
        cohortRepository = mock(ProgramCohortRepository.class);
        enrollmentActivityPort = mock(CurriculumPlanEnrollmentActivityPort.class);
        editor = new ProgramCohortEditor(cohortRepository, enrollmentActivityPort);
        cohort = new ProgramCohort();
        cohort.setPlan(CurriculumPlan.builder().totalYears(3).totalMonths(30).build());
        cohort.setAdmissionStart(LocalDate.of(2026, 12, 1));
        cohort.setAdmissionEnd(LocalDate.of(2027, 1, 5));
        cohort.setCursadaStart(LocalDate.of(2027, 3, 1));
        when(cohortRepository.findById(COHORT_ID)).thenReturn(Optional.of(cohort));
        when(cohortRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void cohortWithoutEnrollmentsChangesItsDates() {
        when(enrollmentActivityPort.hasEnrollmentsInCohort(COHORT_ID)).thenReturn(false);

        editor.changeDates(COHORT_ID, NEW_DATES);

        assertThat(cohort.getAdmissionStart()).isEqualTo(NEW_DATES.admissionStart());
        assertThat(cohort.getAdmissionEnd()).isEqualTo(NEW_DATES.admissionEnd());
        assertThat(cohort.getCursadaStart()).isEqualTo(NEW_DATES.cursadaStart());
        assertThat(cohort.getExpectedGraduationOn()).isEqualTo(LocalDate.of(2029, 9, 14));
    }

    @Test
    void cohortWithEnrollmentsKeepsItsDatesAndIsRejected() {
        when(enrollmentActivityPort.hasEnrollmentsInCohort(COHORT_ID)).thenReturn(true);

        assertThatThrownBy(() -> editor.changeDates(COHORT_ID, NEW_DATES))
                .isInstanceOf(ProgramCohortHasEnrollmentsException.class);

        assertThat(cohort.getCursadaStart()).isEqualTo(LocalDate.of(2027, 3, 1));
        verify(cohortRepository, never()).save(any());
    }

    @Test
    void missingCohortIsReportedAsNotFound() {
        when(cohortRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> editor.changeDates(99L, NEW_DATES)).isInstanceOf(ProgramCohortNotFoundException.class);
    }
}
