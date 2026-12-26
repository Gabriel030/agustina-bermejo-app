package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectLossReason;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ProspectFollowUpResponse(
        Long studentId,
        ProspectStage stage,
        @Schema(nullable = true) ProspectSource source,
        @Schema(nullable = true) ProspectLossReason lossReason,
        @Schema(nullable = true) Long assignedPersonId,
        @Schema(nullable = true) String assignedPersonName,
        Long version,
        LocalDateTime updatedAt,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programCohortId) {

    public static ProspectFollowUpResponse from(ProspectFollowUp followUp, String assignedPersonName) {
        return new ProspectFollowUpResponse(followUp.getStudentId(), followUp.getStage(), followUp.getSource(),
                followUp.getLossReason(), followUp.getAssignedPersonId(), assignedPersonName, followUp.getVersion(), followUp.getUpdatedAt(), null, null);
    }

    public ProspectFollowUpResponse withInterest(Long interestProgramId, Long interestProgramCohortId) {
        return new ProspectFollowUpResponse(studentId, stage, source, lossReason, assignedPersonId, assignedPersonName, version, updatedAt,
                interestProgramId, interestProgramCohortId);
    }
}
