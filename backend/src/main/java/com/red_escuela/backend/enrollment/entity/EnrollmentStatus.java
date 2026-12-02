package com.red_escuela.backend.enrollment.entity;

import java.util.List;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public enum EnrollmentStatus {
    ENROLLED,
    IN_PROGRESS,
    REGULAR,
    APPROVED,
    FAILED,
    WITHDRAWN,
    WAITLISTED,

    WAITLIST_EXPIRED,

    APPROVAL_PENDING;

    public static List<EnrollmentStatus> attending() {
        return List.of(ENROLLED, IN_PROGRESS);
    }

    public static List<EnrollmentStatus> attendingOrWaitlisted() {
        return List.of(ENROLLED, IN_PROGRESS, WAITLISTED);
    }

    public static List<EnrollmentStatus> occupyingSeat() {
        return List.of(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING);
    }

    public static List<EnrollmentStatus> occupyingSeatOrWaitlisted() {
        return List.of(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING, WAITLISTED);
    }

    public static List<EnrollmentStatus> occupyingSeatOrApproved() {
        return List.of(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING, APPROVED);
    }

    public static List<EnrollmentStatus> occupyingOrGraded() {
        return List.of(ENROLLED, IN_PROGRESS, REGULAR, APPROVAL_PENDING, APPROVED, FAILED);
    }

    public static List<EnrollmentStatus> coursePassed() {
        return List.of(APPROVED, REGULAR, APPROVAL_PENDING);
    }
}
