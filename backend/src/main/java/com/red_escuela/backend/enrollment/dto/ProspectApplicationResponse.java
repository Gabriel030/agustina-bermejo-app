package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus;

public record ProspectApplicationResponse(
        Long applicationId,
        Long programId,
        String programName,
        Long cohortId,
        ProgramEnrollmentApplicationStatus status,
        boolean alreadyExisted,
        ProspectFollowUpResponse followUp) {
}
