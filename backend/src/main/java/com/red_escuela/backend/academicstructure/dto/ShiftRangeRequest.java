package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.SectionShift;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record ShiftRangeRequest(
        @NotNull SectionShift shift,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean active
) {
    public boolean isActive() {
        return active == null || active;
    }
}
