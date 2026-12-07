package com.red_escuela.backend.attendance.api;

import java.util.Set;

public record AttendanceRiskScope(Long programId, Long termId, AttendanceRiskStatus status, boolean unrestricted,
                                  Set<Long> subjectSectionIds, Set<Long> programCohortIds) {

    private static final Long NO_ID = -1L;

    public AttendanceRiskScope {
        subjectSectionIds = Set.copyOf(subjectSectionIds);
        programCohortIds = Set.copyOf(programCohortIds);
    }

    public AttendanceRiskScope(Long programId, Long termId, AttendanceRiskStatus status) {
        this(programId, termId, status, true, Set.of(), Set.of());
    }

    public AttendanceRiskScope(Long programId, Long termId) {
        this(programId, termId, null);
    }

    String statusName() {
        return status == null ? null : status.name();
    }

    Set<Long> subjectSectionIdsForQuery() {
        return subjectSectionIds.isEmpty() ? Set.of(NO_ID) : subjectSectionIds;
    }

    Set<Long> programCohortIdsForQuery() {
        return programCohortIds.isEmpty() ? Set.of(NO_ID) : programCohortIds;
    }
}
