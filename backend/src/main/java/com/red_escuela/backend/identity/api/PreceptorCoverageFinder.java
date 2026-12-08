package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

@Component
@Transactional(readOnly = true)
public class PreceptorCoverageFinder {

    private final PreceptorAssignmentRepository preceptorAssignmentRepository;

    public PreceptorCoverageFinder(PreceptorAssignmentRepository preceptorAssignmentRepository) {
        this.preceptorAssignmentRepository = preceptorAssignmentRepository;
    }

    public List<OrphanedPreceptorAssignment> orphanedAssignmentsOf(Long personId) {
        return preceptorAssignmentRepository.findOrphanedByPersonId(personId).stream()
                .map(PreceptorCoverageFinder::toOrphanedAssignment)
                .toList();
    }

    public List<OrphanedPreceptorAssignment> allOrphanedAssignments() {
        return preceptorAssignmentRepository.findAllOrphaned().stream()
                .map(PreceptorCoverageFinder::toOrphanedAssignment)
                .toList();
    }

    public Set<Long> subjectSectionIdsWithoutActivePreceptor(Collection<Long> subjectSectionIds) {
        return withoutActivePreceptor(subjectSectionIds, preceptorAssignmentRepository::findSubjectSectionIdsWithActivePreceptor);
    }

    public Set<Long> courseSectionIdsWithoutActivePreceptor(Collection<Long> courseSectionIds) {
        return withoutActivePreceptor(courseSectionIds, preceptorAssignmentRepository::findCourseSectionIdsWithActivePreceptor);
    }

    public Set<Long> programCohortIdsWithoutActivePreceptor(Collection<Long> programCohortIds) {
        return withoutActivePreceptor(programCohortIds, preceptorAssignmentRepository::findProgramCohortIdsWithActivePreceptor);
    }

    public Set<Long> courseIdsWithoutActivePreceptor(Collection<Long> courseIds) {
        return withoutActivePreceptor(courseIds, preceptorAssignmentRepository::findCourseIdsWithActivePreceptor);
    }

    public Set<Long> targetIdsWithoutActivePreceptor(PreceptorTargetKind kind, Collection<Long> targetIds) {
        return switch (kind) {
            case SUBJECT_SECTION -> subjectSectionIdsWithoutActivePreceptor(targetIds);
            case COURSE_SECTION -> courseSectionIdsWithoutActivePreceptor(targetIds);
            case PROGRAM_COHORT -> programCohortIdsWithoutActivePreceptor(targetIds);
            case COURSE -> courseIdsWithoutActivePreceptor(targetIds);
        };
    }

    private Set<Long> withoutActivePreceptor(Collection<Long> targetIds, Function<Collection<Long>, List<Long>> withActivePreceptor) {
        if (targetIds.isEmpty()) {
            return Set.of();
        }
        Set<Long> uncovered = new LinkedHashSet<>(targetIds);
        uncovered.removeAll(withActivePreceptor.apply(targetIds));
        return Set.copyOf(uncovered);
    }

    private static OrphanedPreceptorAssignment toOrphanedAssignment(PreceptorAssignment assignment) {
        if (assignment.getSubjectSectionId() != null) {
            return new OrphanedPreceptorAssignment(assignment.getId(), assignment.getPersonId(),
                    PreceptorTargetKind.SUBJECT_SECTION, assignment.getSubjectSectionId());
        }
        if (assignment.getCourseSectionId() != null) {
            return new OrphanedPreceptorAssignment(assignment.getId(), assignment.getPersonId(),
                    PreceptorTargetKind.COURSE_SECTION, assignment.getCourseSectionId());
        }
        if (assignment.getProgramCohortId() != null) {
            return new OrphanedPreceptorAssignment(assignment.getId(), assignment.getPersonId(),
                    PreceptorTargetKind.PROGRAM_COHORT, assignment.getProgramCohortId());
        }
        return new OrphanedPreceptorAssignment(assignment.getId(), assignment.getPersonId(),
                PreceptorTargetKind.COURSE, assignment.getCourseId());
    }
}
