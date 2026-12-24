package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.academicstructure.api.StudentPlanStanding;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record PlanCorrectionImpact(List<StudentImpact> canNowEnroll, List<StudentImpact> nowFailing,
                                   List<StudentImpact> graduationBroken, int unchanged) {

    public record SubjectImpact(Long subjectId, List<String> missingPrerequisiteNames) {
    }

    public record StudentImpact(Long programEnrollmentId, Long programCohortId, List<SubjectImpact> subjects) {
    }

    public static PlanCorrectionImpact between(List<StudentPlanStanding> before, List<StudentPlanStanding> after) {
        Map<Long, StudentPlanStanding> afterByEnrollment = after.stream()
                .collect(Collectors.toMap(StudentPlanStanding::programEnrollmentId, Function.identity()));
        List<StudentImpact> canNowEnroll = before.stream()
                .map(standing -> loosenedFor(standing, afterByEnrollment.get(standing.programEnrollmentId())))
                .filter(PlanCorrectionImpact::hasSubjects)
                .toList();
        List<StudentImpact> nowFailing = before.stream()
                .map(standing -> hardenedFor(standing, afterByEnrollment.get(standing.programEnrollmentId())))
                .filter(PlanCorrectionImpact::hasSubjects)
                .toList();
        List<StudentImpact> graduationBroken = before.stream()
                .filter(standing -> graduationBrokenFor(standing, afterByEnrollment.get(standing.programEnrollmentId())))
                .map(standing -> new StudentImpact(standing.programEnrollmentId(), standing.programCohortId(), List.of()))
                .toList();
        Set<Long> changedEnrollmentIds = Stream.of(canNowEnroll, nowFailing, graduationBroken)
                .flatMap(List::stream)
                .map(StudentImpact::programEnrollmentId)
                .collect(Collectors.toSet());
        return new PlanCorrectionImpact(canNowEnroll, nowFailing, graduationBroken, before.size() - changedEnrollmentIds.size());
    }

    private static StudentImpact loosenedFor(StudentPlanStanding before, StudentPlanStanding after) {
        List<SubjectImpact> subjects = before.evaluatedSubjectIds().stream()
                .filter(after.evaluatedSubjectIds()::contains)
                .filter(before::hasUnmetPrerequisitesIn)
                .filter(subjectId -> !after.hasUnmetPrerequisitesIn(subjectId))
                .sorted()
                .map(subjectId -> new SubjectImpact(subjectId, List.of()))
                .toList();
        return new StudentImpact(before.programEnrollmentId(), before.programCohortId(), subjects);
    }

    private static StudentImpact hardenedFor(StudentPlanStanding before, StudentPlanStanding after) {
        List<SubjectImpact> subjects = before.evaluatedSubjectIds().stream()
                .filter(after.evaluatedSubjectIds()::contains)
                .filter(subjectId -> !before.hasUnmetPrerequisitesIn(subjectId))
                .filter(after::hasUnmetPrerequisitesIn)
                .sorted()
                .map(subjectId -> new SubjectImpact(subjectId, after.unmetPrerequisiteNamesOf(subjectId)))
                .toList();
        return new StudentImpact(before.programEnrollmentId(), before.programCohortId(), subjects);
    }

    private static boolean graduationBrokenFor(StudentPlanStanding before, StudentPlanStanding after) {
        return before.graduationEligible() && !after.graduationEligible();
    }

    private static boolean hasSubjects(StudentImpact studentImpact) {
        return !studentImpact.subjects().isEmpty();
    }

}
