package com.red_escuela.backend.enrollment.api;

public record CourseReceiptStatusView(String status, String rejectionReason) {

    private static final String PENDING_REVIEW = "PENDING_REVIEW";

    public boolean isPendingReview() {
        return PENDING_REVIEW.equals(status);
    }
}
