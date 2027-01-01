package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record AssignInstructorRequest(
        @NotNull Long instructorId, @NotNull InstructorRole role,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime startAt,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime endAt,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer hoursPerWeek,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes) {
}
