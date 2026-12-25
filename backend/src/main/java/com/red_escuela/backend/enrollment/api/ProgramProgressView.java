package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.shared.domain.Grade;

import java.util.List;

public record ProgramProgressView(
        Long programEnrollmentId, int accumulatedCredits, int requiredCredits,
        List<String> pendingMandatorySubjects, List<ElectiveGroupProgressView> electiveGroups,
        boolean eligibleToComplete, boolean hasActiveCoursework, Grade overallAverage, boolean usesCredits) {

    public ProgramProgressView(
            Long programEnrollmentId, int accumulatedCredits, int requiredCredits,
            List<String> pendingMandatorySubjects, List<ElectiveGroupProgressView> electiveGroups,
            boolean eligibleToComplete, boolean hasActiveCoursework, Grade overallAverage) {
        this(programEnrollmentId, accumulatedCredits, requiredCredits, pendingMandatorySubjects, electiveGroups,
                eligibleToComplete, hasActiveCoursework, overallAverage, true);
    }
}
