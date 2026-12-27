package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateAttendanceRiskThresholdSettingRequest(@NotNull Percentage nearLimitPercent) {

    private static final BigDecimal MINIMUM_POINTS = BigDecimal.ONE;

    @Schema(hidden = true)
    @AssertTrue(message = "El porcentaje tiene que estar entre 1 y 100")
    public boolean isWithinAllowedRange() {
        return nearLimitPercent == null || nearLimitPercent.points().compareTo(MINIMUM_POINTS) >= 0;
    }
}
