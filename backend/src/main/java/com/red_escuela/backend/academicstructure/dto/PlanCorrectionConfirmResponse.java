package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.entity.PlanStructureCorrection;

import java.time.LocalDateTime;

public record PlanCorrectionConfirmResponse(Long id, Long planId, PlanCorrectionType type, boolean hardens,
                                            int canNowEnrollCount, int nowFailingCount, int graduationBrokenCount,
                                            String newFingerprint, LocalDateTime createdAt) {

    public static PlanCorrectionConfirmResponse of(PlanStructureCorrection correction, String newFingerprint) {
        return new PlanCorrectionConfirmResponse(correction.getId(), correction.getPlanId(),
                correction.getCorrectionType(), correction.isHardens(), correction.getCanNowEnrollCount(),
                correction.getNowFailingCount(), correction.getGraduationBrokenCount(), newFingerprint,
                correction.getCreatedAt());
    }
}
