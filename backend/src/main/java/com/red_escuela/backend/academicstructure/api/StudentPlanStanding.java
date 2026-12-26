package com.red_escuela.backend.academicstructure.api;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record StudentPlanStanding(Long programEnrollmentId, Long programCohortId, Set<Long> evaluatedSubjectIds,
                                  Map<Long, List<String>> unmetPrerequisiteNamesBySubjectId,
                                  boolean graduationEligible) {

    public boolean hasUnmetPrerequisitesIn(Long subjectId) {
        return unmetPrerequisiteNamesBySubjectId.containsKey(subjectId);
    }

    public List<String> unmetPrerequisiteNamesOf(Long subjectId) {
        return unmetPrerequisiteNamesBySubjectId.getOrDefault(subjectId, List.of());
    }
}
