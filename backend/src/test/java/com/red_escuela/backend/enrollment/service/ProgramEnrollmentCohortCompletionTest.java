package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.ProgramCohortFinder;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentCohortSuggestionResponse;
import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.exception.ProgramEnrollmentCohortAlreadySetException;
import com.red_escuela.backend.enrollment.exception.ProgramEnrollmentCohortSuggestionMissingException;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProgramEnrollmentCohortCompletionTest {

    private ProgramEnrollmentRepository repository;
    private ProgramCohortFinder cohortFinder;
    private ProgramEnrollmentCohortCompletion completion;
    private ProgramEnrollment enrollment;

    @BeforeEach
    void setUp() {
        repository = mock(ProgramEnrollmentRepository.class);
        cohortFinder = mock(ProgramCohortFinder.class);
        completion = new ProgramEnrollmentCohortCompletion(repository, cohortFinder);
        Program program = mock(Program.class);
        when(program.getId()).thenReturn(7L);
        when(program.getName()).thenReturn("Tecnicatura");
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(3L);
        enrollment = new ProgramEnrollment();
        enrollment.setProgram(program);
        enrollment.setStudent(student);
        enrollment.setEnrollmentDate(LocalDateTime.of(2023, 3, 14, 10, 0));
        when(repository.findById(5L)).thenReturn(Optional.of(enrollment));
        when(repository.saveAndFlush(any(ProgramEnrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private ProgramCohortView view(long id, String code, LocalDate start, LocalDate end) {
        return new ProgramCohortView(id, code, 7L, 1L, null, 1L, "Plan", CohortIntake.FIRST, start, end, end.plusDays(10), LocalDateTime.now(), null, 1L, null);
    }

    @Test
    void suggestsCohortWhoseAdmissionWindowContainsEnrollmentDate() {
        when(cohortFinder.findViewsByProgramId(7L)).thenReturn(List.of(
                view(1, "2022-2C", LocalDate.of(2022, 7, 1), LocalDate.of(2022, 8, 30)),
                view(2, "2023-1C", LocalDate.of(2023, 2, 1), LocalDate.of(2023, 3, 30))));

        ProgramEnrollmentCohortSuggestionResponse suggestion = completion.suggest(5L);

        assertThat(suggestion.cohortCode()).isEqualTo("2023-1C");
        assertThat(suggestion.enrollmentDate()).isEqualTo(LocalDate.of(2023, 3, 14));
    }

    @Test
    void suggestsLatestCohortStartedBeforeEnrollmentWhenNoWindowContainsIt() {
        when(cohortFinder.findViewsByProgramId(7L)).thenReturn(List.of(
                view(1, "2022-2C", LocalDate.of(2022, 7, 1), LocalDate.of(2022, 8, 30)),
                view(3, "2024-1C", LocalDate.of(2024, 2, 1), LocalDate.of(2024, 3, 30))));

        assertThat(completion.suggest(5L).cohortCode()).isEqualTo("2022-2C");
    }

    @Test
    void returnsNoSuggestionWhenProgramHasNoCohortBeforeTheEnrollment() {
        when(cohortFinder.findViewsByProgramId(7L)).thenReturn(List.of(
                view(3, "2024-1C", LocalDate.of(2024, 2, 1), LocalDate.of(2024, 3, 30))));

        assertThat(completion.suggest(5L).cohortCode()).isNull();
    }

    @Test
    void completeAssignsSuggestedCohort() {
        ProgramCohort cohort = mock(ProgramCohort.class);
        when(cohortFinder.findViewsByProgramId(7L)).thenReturn(List.of(
                view(2, "2023-1C", LocalDate.of(2023, 2, 1), LocalDate.of(2023, 3, 30))));
        when(cohortFinder.findOrThrow(2L)).thenReturn(cohort);

        ProgramEnrollmentResponse response = completion.complete(5L);

        assertThat(enrollment.getProgramCohort()).isSameAs(cohort);
        assertThat(response.id()).isEqualTo(enrollment.getId());
    }

    @Test
    void completeFailsWhenThereIsNothingToSuggest() {
        when(cohortFinder.findViewsByProgramId(7L)).thenReturn(List.of());

        assertThatThrownBy(() -> completion.complete(5L)).isInstanceOf(ProgramEnrollmentCohortSuggestionMissingException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void completeFailsWhenCohortIsAlreadySet() {
        enrollment.setProgramCohort(mock(ProgramCohort.class));

        assertThatThrownBy(() -> completion.complete(5L)).isInstanceOf(ProgramEnrollmentCohortAlreadySetException.class);
        assertThatThrownBy(() -> completion.suggest(5L)).isInstanceOf(ProgramEnrollmentCohortAlreadySetException.class);
    }

    @Test
    void failsWhenEnrollmentDoesNotExist() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> completion.suggest(99L)).isInstanceOf(ProgramEnrollmentNotFoundException.class);
    }
}
