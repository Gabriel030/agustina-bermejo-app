package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.ProspectLossReason;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.identity.api.StudentOnboardingSummary;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ProspectListItemResponse(
        Long id,
        Long personId,
        String nombre,
        String apellido,
        String email,
        String telefono,
        Boolean emailVerified,
        LocalDateTime registeredAt,
        List<DocumentType> missingDocuments,
        ProspectStage stage,
        @Schema(nullable = true) ProspectSource source,
        @Schema(nullable = true) ProspectLossReason lossReason,
        @Schema(nullable = true) Long assignedPersonId,
        @Schema(nullable = true) String assignedPersonName,
        Long followUpVersion,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime lastContactAt,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate nextTaskDueDate,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programCohortId) {

    public static ProspectListItemResponse of(StudentOnboardingSummary prospect, List<DocumentType> missingDocuments,
                                              ProspectFollowUpResponse followUp) {
        return new ProspectListItemResponse(prospect.studentId(), prospect.personId(), prospect.firstName(),
                prospect.lastName(), prospect.email(), prospect.phoneNumber(), prospect.emailVerified(),
                prospect.registeredAt(), missingDocuments, followUp.stage(), followUp.source(), followUp.lossReason(),
                followUp.assignedPersonId(), followUp.assignedPersonName(), followUp.version(), null, null, followUp.programId(), followUp.programCohortId());
    }
}
