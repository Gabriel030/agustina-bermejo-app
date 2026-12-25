package com.red_escuela.backend.enrollment.api;

import java.util.List;

public record StudentRosterRowView(Long enrollmentId, Long studentId, String lastname, String name, String documentNumber,
                                   String cohortCode, Integer entryYear, boolean paused,
                                   List<Long> activeSectionEnrollmentIds) {

    public int activeSubjectCount() {
        return activeSectionEnrollmentIds.size();
    }
}
