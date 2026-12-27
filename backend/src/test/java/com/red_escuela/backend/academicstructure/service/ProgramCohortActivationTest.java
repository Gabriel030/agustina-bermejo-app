package com.red_escuela.backend.academicstructure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.api.ProgramCohortNotFoundException;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProgramCohortActivationTest {

    private static final Long COHORT_ID = 4L;
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-05T12:00:00Z"), ZoneOffset.UTC);

    private ProgramCohortRepository cohortRepository;
    private ProgramCohortActivation activation;
    private ProgramCohort cohort;

    @BeforeEach
    void setUp() {
        cohortRepository = mock(ProgramCohortRepository.class);
        activation = new ProgramCohortActivation(cohortRepository, CLOCK);
        cohort = new ProgramCohort();
        cohort.setAdmissionStart(LocalDate.of(2027, 1, 1));
        cohort.setAdmissionEnd(LocalDate.of(2027, 1, 31));
        cohort.markOpened(LocalDateTime.of(2026, 12, 1, 8, 0));
        when(cohortRepository.findById(COHORT_ID)).thenReturn(Optional.of(cohort));
        when(cohortRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void givenActiveCohort_whenDeactivating_thenItStopsAcceptingAdmissions() {
        ProgramCohort deactivated = activation.deactivate(COHORT_ID);

        assertThat(deactivated.getDeactivatedAt()).isEqualTo(LocalDateTime.of(2027, 1, 5, 12, 0));
        assertThat(deactivated.isAdmissionOpenOn(LocalDate.of(2027, 1, 10))).isFalse();
    }

    @Test
    void givenDeactivatedCohort_whenDeactivatingAgain_thenTheFirstDateIsKept() {
        activation.deactivate(COHORT_ID);
        LocalDateTime firstDeactivation = cohort.getDeactivatedAt();

        ProgramCohort again = activation.deactivate(COHORT_ID);

        assertThat(again.getDeactivatedAt()).isEqualTo(firstDeactivation);
    }

    @Test
    void givenDeactivatedCohort_whenReactivating_thenItAcceptsAdmissionsAgain() {
        activation.deactivate(COHORT_ID);

        ProgramCohort reactivated = activation.reactivate(COHORT_ID);

        assertThat(reactivated.isDeactivated()).isFalse();
        assertThat(reactivated.isAdmissionOpenOn(LocalDate.of(2027, 1, 10))).isTrue();
    }

    @Test
    void givenUnknownCohort_whenDeactivating_thenItIsNotFound() {
        assertThatThrownBy(() -> activation.deactivate(99L)).isInstanceOf(ProgramCohortNotFoundException.class);
    }
}
