package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PreceptorCoverageFinderTest {

    private final PreceptorAssignmentRepository repository = mock(PreceptorAssignmentRepository.class);
    private final PreceptorCoverageFinder finder = new PreceptorCoverageFinder(repository);

    @Test
    void mapsEachAssignmentTargetToItsKind() {
        when(repository.findOrphanedByPersonId(5L)).thenReturn(List.of(
                PreceptorAssignment.builder().id(1L).personId(5L).subjectSectionId(10L).build(),
                PreceptorAssignment.builder().id(2L).personId(5L).courseSectionId(20L).build(),
                PreceptorAssignment.builder().id(3L).personId(5L).programCohortId(30L).build(),
                PreceptorAssignment.builder().id(4L).personId(5L).courseId(40L).build()));

        assertThat(finder.orphanedAssignmentsOf(5L)).containsExactly(
                new OrphanedPreceptorAssignment(1L, 5L, PreceptorTargetKind.SUBJECT_SECTION, 10L),
                new OrphanedPreceptorAssignment(2L, 5L, PreceptorTargetKind.COURSE_SECTION, 20L),
                new OrphanedPreceptorAssignment(3L, 5L, PreceptorTargetKind.PROGRAM_COHORT, 30L),
                new OrphanedPreceptorAssignment(4L, 5L, PreceptorTargetKind.COURSE, 40L));
    }

    @Test
    void cohortWithoutAnActiveResponsibleIsReportedAsUncovered() {
        when(repository.findProgramCohortIdsWithActivePreceptor(List.of(1L, 2L, 3L))).thenReturn(List.of(2L));

        assertThat(finder.programCohortIdsWithoutActivePreceptor(List.of(1L, 2L, 3L))).containsExactlyInAnyOrder(1L, 3L);
    }

    @Test
    void emptyInputDoesNotQueryTheRepository() {
        assertThat(finder.subjectSectionIdsWithoutActivePreceptor(Set.of())).isEmpty();
        assertThat(finder.courseSectionIdsWithoutActivePreceptor(Set.of())).isEmpty();
        assertThat(finder.programCohortIdsWithoutActivePreceptor(Set.of())).isEmpty();
        assertThat(finder.courseIdsWithoutActivePreceptor(Set.of())).isEmpty();
        verify(repository, never()).findCourseIdsWithActivePreceptor(org.mockito.ArgumentMatchers.any());
    }
}
