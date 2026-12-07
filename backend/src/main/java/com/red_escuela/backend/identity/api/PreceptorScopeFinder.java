package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.entity.PreceptorCoverageTarget;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageTargetRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class PreceptorScopeFinder {

    private final PreceptorAssignmentRepository preceptorAssignmentRepository;

    private final PreceptorCoverageTargetRepository preceptorCoverageTargetRepository;

    public PreceptorScopeFinder(PreceptorAssignmentRepository preceptorAssignmentRepository,
                                PreceptorCoverageTargetRepository preceptorCoverageTargetRepository) {
        this.preceptorAssignmentRepository = preceptorAssignmentRepository;
        this.preceptorCoverageTargetRepository = preceptorCoverageTargetRepository;
    }

    public Set<Long> assignedSubjectSectionIds(Long personId) {
        return idsOf(personId, PreceptorAssignment::getSubjectSectionId, PreceptorCoverageTarget::getSubjectSectionId);
    }

    public Set<Long> assignedCourseSectionIds(Long personId) {
        return idsOf(personId, PreceptorAssignment::getCourseSectionId, PreceptorCoverageTarget::getCourseSectionId);
    }

    public Set<Long> assignedProgramCohortIds(Long personId) {
        return idsOf(personId, PreceptorAssignment::getProgramCohortId, PreceptorCoverageTarget::getProgramCohortId);
    }

    public Set<Long> responsiblePersonIdsOfCohort(Long programCohortId) {
        return preceptorAssignmentRepository.findByProgramCohortId(programCohortId).stream()
                .map(PreceptorAssignment::getPersonId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<Long> subjectSectionIdsWithPreceptor(Collection<Long> subjectSectionIds) {
        if (subjectSectionIds.isEmpty()) {
            return Set.of();
        }
        return preceptorAssignmentRepository.findBySubjectSectionIdIn(subjectSectionIds).stream()
                .map(PreceptorAssignment::getSubjectSectionId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<Long> responsiblePersonIdsOfCourse(Long courseId) {
        return preceptorAssignmentRepository.findByCourseId(courseId).stream()
                .map(PreceptorAssignment::getPersonId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<Long> courseSectionIdsWithPreceptor(Collection<Long> courseSectionIds) {
        if (courseSectionIds.isEmpty()) {
            return Set.of();
        }
        return preceptorAssignmentRepository.findByCourseSectionIdIn(courseSectionIds).stream()
                .map(PreceptorAssignment::getCourseSectionId)
                .collect(Collectors.toUnmodifiableSet());
    }

    private Set<Long> idsOf(Long personId, Function<PreceptorAssignment, Long> ownTarget,
                            Function<PreceptorCoverageTarget, Long> coveredTarget) {
        Set<Long> ids = new HashSet<>();
        preceptorAssignmentRepository.findByPersonId(personId).stream()
                .map(ownTarget)
                .filter(Objects::nonNull)
                .forEach(ids::add);
        preceptorCoverageTargetRepository.findInEffectByReplacementPersonId(personId, ApplicationTime.today()).stream()
                .map(coveredTarget)
                .filter(Objects::nonNull)
                .forEach(ids::add);
        return Set.copyOf(ids);
    }
}
