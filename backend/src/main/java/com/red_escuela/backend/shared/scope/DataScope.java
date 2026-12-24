package com.red_escuela.backend.shared.scope;

import java.util.Set;

public record DataScope(boolean unrestricted, Set<Long> subjectSectionIds, Set<Long> courseSectionIds,
                        Set<Long> programCohortIds) {

    private static final DataScope UNRESTRICTED = new DataScope(true, Set.of(), Set.of(), Set.of());

    public DataScope {
        subjectSectionIds = Set.copyOf(subjectSectionIds);
        courseSectionIds = Set.copyOf(courseSectionIds);
        programCohortIds = Set.copyOf(programCohortIds);
    }

    public static DataScope unrestrictedScope() {
        return UNRESTRICTED;
    }

    public static DataScope limitedTo(DataScopeLinks links) {
        return new DataScope(false, links.subjectSectionIds(), links.courseSectionIds(), links.programCohortIds());
    }

    public boolean coversSubjectSection(Long sectionId) {
        return unrestricted || subjectSectionIds.contains(sectionId);
    }

    public boolean coversCourseSection(Long sectionId) {
        return unrestricted || courseSectionIds.contains(sectionId);
    }

    public boolean coversProgramCohort(Long programCohortId) {
        return unrestricted || programCohortIds.contains(programCohortId);
    }
}
