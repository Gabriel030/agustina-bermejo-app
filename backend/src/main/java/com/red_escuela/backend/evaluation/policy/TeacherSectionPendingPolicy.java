package com.red_escuela.backend.evaluation.policy;

import com.red_escuela.backend.evaluation.domain.TeacherSectionPendingKind;

import java.time.LocalDate;
import java.util.Optional;

public final class TeacherSectionPendingPolicy {

    public record Facts(
            boolean programSection,
            String configStatus,
            LocalDate configDeadline,
            LocalDate configSubmittedOn,
            LocalDate configReviewedOn,
            LocalDate today,
            Integer unpublishedGradesCount,
            String unpublishedGradesLabel,
            LocalDate lastUntakenClass) {
    }

    public record Outcome(TeacherSectionPendingKind kind, LocalDate date, Integer count, String assessmentName) {
    }

    private TeacherSectionPendingPolicy() {
    }

    public static Outcome resolve(Facts facts) {
        return late(facts)
                .or(() -> rejected(facts))
                .or(() -> unpublishedGrades(facts))
                .or(() -> untakenAttendance(facts))
                .or(() -> awaitingDirection(facts))
                .orElseGet(() -> new Outcome(TeacherSectionPendingKind.UP_TO_DATE, null, null, null));
    }

    private static Optional<Outcome> late(Facts facts) {
        boolean overdue = facts.programSection() && "DRAFT".equals(facts.configStatus())
                && facts.configDeadline() != null && facts.today().isAfter(facts.configDeadline());
        return overdue
                ? Optional.of(new Outcome(TeacherSectionPendingKind.LATE, facts.configDeadline(), null, null))
                : Optional.empty();
    }

    private static Optional<Outcome> rejected(Facts facts) {
        return "REJECTED".equals(facts.configStatus())
                ? Optional.of(new Outcome(TeacherSectionPendingKind.REJECTED, facts.configReviewedOn(), null, null))
                : Optional.empty();
    }

    private static Optional<Outcome> unpublishedGrades(Facts facts) {
        return facts.unpublishedGradesCount() != null && facts.unpublishedGradesCount() > 0
                ? Optional.of(new Outcome(TeacherSectionPendingKind.GRADES_UNPUBLISHED, null,
                        facts.unpublishedGradesCount(), facts.unpublishedGradesLabel()))
                : Optional.empty();
    }

    private static Optional<Outcome> untakenAttendance(Facts facts) {
        return facts.lastUntakenClass() != null
                ? Optional.of(new Outcome(TeacherSectionPendingKind.ATTENDANCE_PENDING, facts.lastUntakenClass(), null, null))
                : Optional.empty();
    }

    private static Optional<Outcome> awaitingDirection(Facts facts) {
        return "PENDING_APPROVAL".equals(facts.configStatus())
                ? Optional.of(new Outcome(TeacherSectionPendingKind.AWAITING_DIRECTION, facts.configSubmittedOn(), null, null))
                : Optional.empty();
    }
}
