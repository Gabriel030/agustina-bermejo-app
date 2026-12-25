package com.red_escuela.backend.enrollment.api;

import java.time.LocalDate;
import java.util.List;

public record IntermediateTitleEligibilityView(Long programEnrollmentId, Long planId, boolean usesCredits,
                                             List<TitleEligibility> titles) {

    public record TitleEligibility(Long titleId, String name, LocalDate validFrom, LocalDate validTo,
                                   Integer minCredits, boolean eligible, LocalDate eligibleSince,
                                   List<MissingSubject> missingSubjects, int accumulatedCredits, int missingCredits) {
    }

    public record MissingSubject(Long programSubjectId, Long subjectId, String subjectName, int credits) {
    }
}
