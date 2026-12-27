package com.red_escuela.backend.shared.scope;

import java.util.HashSet;
import java.util.Set;

public record DataScopeLinks(Set<Long> subjectSectionIds, Set<Long> courseSectionIds, Set<Long> programCohortIds) {

    private static final DataScopeLinks NONE = new DataScopeLinks(Set.of(), Set.of(), Set.of());

    public DataScopeLinks {
        subjectSectionIds = Set.copyOf(subjectSectionIds);
        courseSectionIds = Set.copyOf(courseSectionIds);
        programCohortIds = Set.copyOf(programCohortIds);
    }

    public static DataScopeLinks none() {
        return NONE;
    }

    public DataScopeLinks union(DataScopeLinks other) {
        return new DataScopeLinks(
                unionOf(subjectSectionIds, other.subjectSectionIds),
                unionOf(courseSectionIds, other.courseSectionIds),
                unionOf(programCohortIds, other.programCohortIds));
    }

    private static Set<Long> unionOf(Set<Long> left, Set<Long> right) {
        Set<Long> merged = new HashSet<>(left);
        merged.addAll(right);
        return merged;
    }
}
