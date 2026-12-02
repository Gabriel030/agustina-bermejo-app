package com.red_escuela.backend.enrollment.entity;

import static com.red_escuela.backend.enrollment.entity.EnrollmentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EnrollmentStatusSetsTest {

    @Test
    void attendingContainsOnlyEnrolledAndInProgress() {
        assertThat(attending()).containsExactlyInAnyOrder(ENROLLED, IN_PROGRESS);
    }

    @Test
    void attendingOrWaitlistedAddsWaitlisted() {
        assertThat(attendingOrWaitlisted()).containsExactlyInAnyOrder(ENROLLED, IN_PROGRESS, WAITLISTED);
    }

    @Test
    void occupyingSeatIncludesApprovalPendingAndExcludesFinishedOutcomes() {
        assertThat(occupyingSeat()).containsExactlyInAnyOrder(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING);
    }

    @Test
    void occupyingSeatOrWaitlistedAddsWaitlisted() {
        assertThat(occupyingSeatOrWaitlisted())
                .containsExactlyInAnyOrder(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING, WAITLISTED);
    }

    @Test
    void occupyingSeatOrApprovedAddsApproved() {
        assertThat(occupyingSeatOrApproved())
                .containsExactlyInAnyOrder(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING, APPROVED);
    }

    @Test
    void occupyingOrGradedAddsApprovedAndFailed() {
        assertThat(occupyingOrGraded())
                .containsExactlyInAnyOrder(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING, APPROVED, FAILED);
    }

    @Test
    void coursePassedContainsRegularApprovalPendingAndApproved() {
        assertThat(coursePassed()).containsExactlyInAnyOrder(APPROVED, REGULAR, APPROVAL_PENDING);
    }
}
