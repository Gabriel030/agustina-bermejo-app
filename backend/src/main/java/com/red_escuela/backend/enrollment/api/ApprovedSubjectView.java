package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;

public record ApprovedSubjectView(ProgramSubjectView subject, ApprovalSource approvalSource, boolean keptOutOfPlan) {

    public static ApprovedSubjectView inPlan(ProgramSubjectView subject, ApprovalSource approvalSource) {
        return new ApprovedSubjectView(subject, approvalSource, false);
    }

    public static ApprovedSubjectView keptOutOfPlan(Long subjectId, String subjectName, ApprovalSource approvalSource) {
        ProgramSubjectView subject = new ProgramSubjectView(null, subjectId, subjectName, 0, null, null, null);
        return new ApprovedSubjectView(subject, approvalSource, true);
    }
}
