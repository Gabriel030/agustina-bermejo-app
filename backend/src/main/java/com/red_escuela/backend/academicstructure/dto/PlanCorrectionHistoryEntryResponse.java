package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.entity.PlanStructureCorrection;

import java.time.LocalDateTime;

public record PlanCorrectionHistoryEntryResponse(Long id, Long planId, PlanCorrectionType type, boolean hardens,
                                                 String reason, Long actorPersonId, String actorName,
                                                 int canNowEnrollCount, int nowFailingCount,
                                                 int graduationBrokenCount, LocalDateTime createdAt) {

    public static PlanCorrectionHistoryEntryResponse from(PlanStructureCorrection correction, String actorName) {
        return new PlanCorrectionHistoryEntryResponse(correction.getId(), correction.getPlanId(),
                correction.getCorrectionType(), correction.isHardens(), correction.getReason(),
                correction.getActorPersonId(), actorName, correction.getCanNowEnrollCount(),
                correction.getNowFailingCount(), correction.getGraduationBrokenCount(), correction.getCreatedAt());
    }
}
