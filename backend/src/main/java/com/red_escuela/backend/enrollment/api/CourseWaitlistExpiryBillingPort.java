package com.red_escuela.backend.enrollment.api;

public interface CourseWaitlistExpiryBillingPort {
    void requestRefundReviewForExpiredWaitlist(ExpiredWaitlistEnrollmentFacts facts);
}
