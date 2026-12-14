package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.policy.CurriculumSubjectStatePolicy;

import java.util.Comparator;

public final class MatrixCellStatePolicy {

    private static final Comparator<CourseworkEntry> MOST_RECENT_ATTEMPT = Comparator
            .comparing(CourseworkEntry::enrollmentId, Comparator.nullsFirst(Comparator.<Long>naturalOrder()));

    private final CurriculumSubjectStatePolicy attemptPolicy = new CurriculumSubjectStatePolicy();

    public MatrixCellState stateOf(SubjectStanding standing) {
        if (standing.isApproved()) {
            return MatrixCellState.APPROVED;
        }
        return standing.coursework().stream()
                .filter(entry -> attemptPolicy.countsAsAttempt(entry.status()))
                .max(MOST_RECENT_ATTEMPT)
                .map(entry -> stateOf(entry.status()))
                .orElse(MatrixCellState.NOT_TAKEN);
    }

    private MatrixCellState stateOf(EnrollmentStatus status) {
        return switch (status) {
            case APPROVED -> MatrixCellState.APPROVED;
            case REGULAR -> MatrixCellState.REQUIRES_FINAL;
            case FAILED -> MatrixCellState.RETAKE;
            case ENROLLED, IN_PROGRESS -> MatrixCellState.IN_PROGRESS;
            case APPROVAL_PENDING -> MatrixCellState.APPROVAL_PENDING;
            case WITHDRAWN, WAITLISTED, WAITLIST_EXPIRED -> MatrixCellState.NOT_TAKEN;
        };
    }
}
