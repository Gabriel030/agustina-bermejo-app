package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.dto.ProgramCohortResponse;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProgramCohortCreatorNameResolverTest {

    private final PersonNameFinder personNameFinder = mock(PersonNameFinder.class);
    private final ProgramCohortCreatorNameResolver resolver = new ProgramCohortCreatorNameResolver(personNameFinder);

    @Test
    void assignsEachCohortTheNameOfItsOwnCreatorKeepingTheOrder() {
        when(personNameFinder.findFullNamesByPersonId(List.of(8L, 7L))).thenReturn(Map.of(7L, "Ana Paz", 8L, "Beto Sol"));

        List<ProgramCohortResponse.CohortWithCreator> details = resolver.attachCreatorNames(List.of(cohort(1L, 8L), cohort(2L, 7L), cohort(3L, 8L)));

        assertThat(details).extracting(detail -> detail.cohort().id()).containsExactly(1L, 2L, 3L);
        assertThat(details).extracting(ProgramCohortResponse.CohortWithCreator::createdByName).containsExactly("Beto Sol", "Ana Paz", "Beto Sol");
    }

    private ProgramCohortView cohort(Long id, Long createdByPersonId) {
        LocalDate day = LocalDate.of(2027, 1, 1);
        return new ProgramCohortView(id, "2027-1C", 2L, 3L, 4L, 5L, "Plan", CohortIntake.FIRST, day, day, day, LocalDateTime.of(2027, 1, 1, 8, 0), null,
                createdByPersonId, null);
    }
}
