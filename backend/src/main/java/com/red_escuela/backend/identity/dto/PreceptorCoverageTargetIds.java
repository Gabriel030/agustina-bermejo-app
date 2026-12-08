package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.PreceptorCoverageTarget;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public record PreceptorCoverageTargetIds(List<Long> subjectSectionIds, List<Long> courseSectionIds, List<Long> programCohortIds) {

    public static PreceptorCoverageTargetIds of(List<PreceptorCoverageTarget> targets) {
        return new PreceptorCoverageTargetIds(idsOf(targets, PreceptorCoverageTarget::getSubjectSectionId),
                idsOf(targets, PreceptorCoverageTarget::getCourseSectionId),
                idsOf(targets, PreceptorCoverageTarget::getProgramCohortId));
    }

    public String describe() {
        return "subjectSections=" + subjectSectionIds + ";courseSections=" + courseSectionIds + ";cohorts=" + programCohortIds;
    }

    private static List<Long> idsOf(List<PreceptorCoverageTarget> targets, Function<PreceptorCoverageTarget, Long> target) {
        return targets.stream().map(target).filter(Objects::nonNull).toList();
    }
}
