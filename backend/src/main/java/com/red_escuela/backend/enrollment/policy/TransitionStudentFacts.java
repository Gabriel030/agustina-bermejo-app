package com.red_escuela.backend.enrollment.policy;

import java.time.LocalDate;
import java.util.List;

public record TransitionStudentFacts(TransitionEnrollmentStanding standing, boolean hasOtherEnrollment,
                                     boolean graduationRequestOpen, LocalDate cohortStart,
                                     LocalDate expectedGraduationOn, LocalDate effectiveFrom, LocalDate today,
                                     List<TransitionSubjectFact> subjects, List<PendingSubjectView> simulation) {
}
