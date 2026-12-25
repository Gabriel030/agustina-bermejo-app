package com.red_escuela.backend.evaluation.dto;

import java.util.List;

public record GradeRoundingOverviewResponse(
        GradeRoundingInForceResponse inForce,
        List<GradeRoundingSettingResponse> settings) {
}
