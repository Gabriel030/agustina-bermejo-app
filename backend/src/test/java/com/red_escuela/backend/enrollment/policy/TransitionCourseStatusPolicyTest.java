package com.red_escuela.backend.enrollment.policy;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class TransitionCourseStatusPolicyTest {

    private final TransitionCourseStatusPolicy policy = new TransitionCourseStatusPolicy();

    private static CourseworkAttempt attempt(EnrollmentStatus status, boolean expired) {
        return new CourseworkAttempt(status, expired);
    }

    @Test
    void approvedBeatsEverythingElse() {
        assertThat(policy.statusOf(true, List.of(attempt(EnrollmentStatus.FAILED, false))))
                .isEqualTo(TransitionCourseStatus.APPROVED);
    }

    @Test
    void liveRegularityWithoutFinalIsRegularFinalPending() {
        assertThat(policy.statusOf(false, List.of(attempt(EnrollmentStatus.REGULAR, false))))
                .isEqualTo(TransitionCourseStatus.REGULAR_FINAL_PENDING);
    }

    @Test
    void expiredRegularityIsExpired() {
        assertThat(policy.statusOf(false, List.of(attempt(EnrollmentStatus.REGULAR, true))))
                .isEqualTo(TransitionCourseStatus.REGULARITY_EXPIRED);
    }

    @Test
    void aNewAttemptInProgressBeatsAnExpiredRegularity() {
        assertThat(policy.statusOf(false, List.of(attempt(EnrollmentStatus.REGULAR, true),
                attempt(EnrollmentStatus.IN_PROGRESS, false)))).isEqualTo(TransitionCourseStatus.IN_PROGRESS);
    }

    @Test
    void enrolledIsInProgress() {
        assertThat(policy.statusOf(false, List.of(attempt(EnrollmentStatus.ENROLLED, false))))
                .isEqualTo(TransitionCourseStatus.IN_PROGRESS);
    }

    @Test
    void failedWithoutAnythingElseIsAttemptsExhausted() {
        assertThat(policy.statusOf(false, List.of(attempt(EnrollmentStatus.FAILED, false))))
                .isEqualTo(TransitionCourseStatus.ATTEMPTS_EXHAUSTED);
    }

    @Test
    void withdrawnOrNoCourseworkIsNotStarted() {
        assertThat(policy.statusOf(false, List.of(attempt(EnrollmentStatus.WITHDRAWN, false))))
                .isEqualTo(TransitionCourseStatus.NOT_STARTED);
        assertThat(policy.statusOf(false, List.of())).isEqualTo(TransitionCourseStatus.NOT_STARTED);
    }
}
