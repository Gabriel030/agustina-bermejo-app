package com.red_escuela.backend.evaluation.domain;

public record ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType type, Long instructorId, Long previousInstructorId) {

    private static final String REPLACEMENT_SEPARATOR = "->";

    public String auditDetail() {
        if (previousInstructorId == null) {
            return String.valueOf(instructorId);
        }
        return previousInstructorId + REPLACEMENT_SEPARATOR + instructorId;
    }

    public static ExamBoardTribunalPlannedChange fromAudit(ExamBoardTribunalChangeType type, String auditDetail) {
        if (!auditDetail.contains(REPLACEMENT_SEPARATOR)) {
            return new ExamBoardTribunalPlannedChange(type, Long.valueOf(auditDetail), null);
        }
        String[] ids = auditDetail.split(REPLACEMENT_SEPARATOR);
        return new ExamBoardTribunalPlannedChange(type, Long.valueOf(ids[1]), Long.valueOf(ids[0]));
    }
}
