package com.red_escuela.backend.enrollment.specialist;

public record GraduationImpactedEnrollment(Long programEnrollmentId, String studentName, boolean subjectApproved,
                                           boolean eligibleToCompleteNow, boolean eligibleToCompleteAfter) {

    public boolean changesEligibility() {
        return eligibleToCompleteNow != eligibleToCompleteAfter;
    }
}
