package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.specialist.GraduationImpactedEnrollment;

import java.util.List;

public record SubjectGraduationImpactResponse(Long subjectId, boolean excludedFromGraduation, int affectedCount,
                                              List<AffectedEnrollmentResponse> affected) {

    public record AffectedEnrollmentResponse(Long programEnrollmentId, String studentName, boolean subjectApproved,
                                             boolean eligibleToCompleteNow, boolean eligibleToCompleteAfter) {

        static AffectedEnrollmentResponse from(GraduationImpactedEnrollment impacted) {
            return new AffectedEnrollmentResponse(impacted.programEnrollmentId(), impacted.studentName(),
                    impacted.subjectApproved(), impacted.eligibleToCompleteNow(), impacted.eligibleToCompleteAfter());
        }
    }

    public static SubjectGraduationImpactResponse of(Long subjectId, boolean excludedFromGraduation,
                                                     List<GraduationImpactedEnrollment> impacted) {
        List<AffectedEnrollmentResponse> affected = impacted.stream().map(AffectedEnrollmentResponse::from).toList();
        return new SubjectGraduationImpactResponse(subjectId, excludedFromGraduation, affected.size(), affected);
    }
}
