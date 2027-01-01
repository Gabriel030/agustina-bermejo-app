package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record UpdateCourseEditionRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) TeachingMode teachingMode,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Positive @Max(10000) Integer capacity,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate startDate,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate endDate,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationStart,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationEnd
) {}
