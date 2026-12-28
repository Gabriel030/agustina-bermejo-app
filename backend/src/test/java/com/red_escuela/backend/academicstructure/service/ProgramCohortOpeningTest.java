package com.red_escuela.backend.academicstructure.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.exception.ProgramCohortDeactivatedException;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProgramCohortOpeningTest {

    private static final Long COHORT_ID = 4L;

    @Test
    void givenDeactivatedCohort_whenOpening_thenItIsRejected() {
        ProgramCohortRepository cohortRepository = mock(ProgramCohortRepository.class);
        ProgramCohort cohort = new ProgramCohort();
        cohort.markDeactivated(LocalDateTime.of(2027, 1, 5, 12, 0));
        when(cohortRepository.findById(COHORT_ID)).thenReturn(Optional.of(cohort));
        ProgramCohortOpening opening = new ProgramCohortOpening(cohortRepository, mock(CohortReadinessChecker.class),
                Clock.systemUTC());

        assertThatThrownBy(() -> opening.open(COHORT_ID)).isInstanceOf(ProgramCohortDeactivatedException.class);
    }
}
