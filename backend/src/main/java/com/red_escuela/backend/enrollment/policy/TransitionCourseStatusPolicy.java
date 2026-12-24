package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import java.util.List;
import java.util.function.Predicate;

public class TransitionCourseStatusPolicy {

    public TransitionCourseStatus statusOf(boolean approved, List<CourseworkAttempt> attempts) {
        if (approved) {
            return TransitionCourseStatus.APPROVED;
        }
        if (anyMatch(attempts, TransitionCourseStatusPolicy::isLiveRegularity)) {
            return TransitionCourseStatus.REGULAR_FINAL_PENDING;
        }
        if (anyMatch(attempts, TransitionCourseStatusPolicy::isAttending)) {
            return TransitionCourseStatus.IN_PROGRESS;
        }
        if (anyMatch(attempts, TransitionCourseStatusPolicy::isExpiredRegularity)) {
            return TransitionCourseStatus.REGULARITY_EXPIRED;
        }
        if (anyMatch(attempts, attempt -> attempt.status() == EnrollmentStatus.FAILED)) {
            return TransitionCourseStatus.ATTEMPTS_EXHAUSTED;
        }
        return TransitionCourseStatus.NOT_STARTED;
    }

    private static boolean anyMatch(List<CourseworkAttempt> attempts, Predicate<CourseworkAttempt> predicate) {
        return attempts.stream().anyMatch(predicate);
    }

    private static boolean isAttending(CourseworkAttempt attempt) {
        return EnrollmentStatus.attending().contains(attempt.status());
    }

    private static boolean isLiveRegularity(CourseworkAttempt attempt) {
        return isRegularLike(attempt) && !attempt.regularityExpired();
    }

    private static boolean isExpiredRegularity(CourseworkAttempt attempt) {
        return isRegularLike(attempt) && attempt.regularityExpired();
    }

    private static boolean isRegularLike(CourseworkAttempt attempt) {
        return attempt.status() == EnrollmentStatus.REGULAR || attempt.status() == EnrollmentStatus.APPROVAL_PENDING;
    }
}
