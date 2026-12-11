package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StudentCohortLookupTest {

    private final ProgramEnrollmentRepository repository = mock(ProgramEnrollmentRepository.class);
    private final StudentCohortLookup lookup = new StudentCohortLookup(repository);

    @Test
    void groupsTheCodesOfEachStudentKeepingTheirOrderAndDroppingRepeats() {
        when(repository.findCohortCodesByStudentIds(any(), any())).thenReturn(List.of(
                new Object[]{1L, "2020-1C"}, new Object[]{2L, "2022-2C"}, new Object[]{1L, "2024-1C"}, new Object[]{1L, "2020-1C"}));

        Map<Long, List<String>> codes = lookup.cohortCodesByStudent(List.of(1L, 2L, 3L));

        assertThat(codes.get(1L)).containsExactly("2020-1C", "2024-1C");
        assertThat(codes.get(2L)).containsExactly("2022-2C");
        assertThat(codes).doesNotContainKey(3L);
    }

    @Test
    void asksForNothingWhenThereAreNoStudents() {
        assertThat(lookup.cohortCodesByStudent(List.of())).isEmpty();

        verifyNoInteractions(repository);
    }

    @Test
    void ignoresWithdrawnProgramEnrollmentsWhenFilteringByCode() {
        when(repository.findStudentIdsByCohortCode("2020-1C", ProgramEnrollmentStatus.WITHDRAWN)).thenReturn(List.of(4L, 5L));

        assertThat(lookup.studentIdsWithCohortCode("2020-1C")).containsExactlyInAnyOrder(4L, 5L);
    }

    @Test
    void listsStudentsWhoseProgramEnrollmentHasNoCohort() {
        when(repository.findStudentIdsWithoutCohort(ProgramEnrollmentStatus.WITHDRAWN)).thenReturn(List.of(9L));

        assertThat(lookup.studentIdsWithoutCohort()).containsExactly(9L);
    }
}
