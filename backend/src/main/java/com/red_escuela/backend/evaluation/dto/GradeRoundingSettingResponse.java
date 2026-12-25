package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.GradeRoundingSetting;
import com.red_escuela.backend.shared.domain.GradeRounding;

import java.time.LocalDateTime;

public record GradeRoundingSettingResponse(
        int effectiveFromYear,
        GradeRounding courseworkMode,
        GradeRounding finalMode,
        int finalDecimals,
        LocalDateTime updatedAt) {

    public static GradeRoundingSettingResponse from(GradeRoundingSetting setting) {
        return new GradeRoundingSettingResponse(setting.getEffectiveFromYear(), setting.getCourseworkMode(),
                setting.getFinalMode(), setting.getFinalDecimals(), setting.getUpdatedAt());
    }
}
