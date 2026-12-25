package com.red_escuela.backend.enrollment.dto;

import java.util.List;

public record SubjectGraduationImpactResponse(Long subjectId, boolean excludedFromGraduation, int affectedCount,
                                              List<GraduationImpactEnrollmentResponse> affected) {

    public record GraduationImpactEnrollmentResponse(Long programEnrollmentId, String studentName, boolean subjectApproved,
                                             boolean eligibleToCompleteNow, boolean eligibleToCompleteAfter) {
    }
}
