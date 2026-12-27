package com.red_escuela.backend.enrollment.policy;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public record TransitionFactsSnapshot(TransitionEnrollmentStanding standing, boolean hasOtherEnrollment,
                                      boolean graduationRequestOpen, LocalDate cohortStart,
                                      LocalDate expectedGraduationOn, LocalDate effectiveFrom,
                                      List<TransitionSubjectFact> subjects, List<PendingSubjectView> simulation) {

    public static TransitionFactsSnapshot of(TransitionStudentFacts facts) {
        List<TransitionSubjectFact> subjects = facts.subjects().stream()
                .sorted(Comparator.comparing(TransitionSubjectFact::subjectId)).toList();
        List<PendingSubjectView> simulation = facts.simulation().stream()
                .sorted(Comparator.comparing(PendingSubjectView::subjectId)).toList();
        return new TransitionFactsSnapshot(facts.standing(), facts.hasOtherEnrollment(), facts.graduationRequestOpen(),
                facts.cohortStart(), facts.expectedGraduationOn(), facts.effectiveFrom(), subjects, simulation);
    }
}
