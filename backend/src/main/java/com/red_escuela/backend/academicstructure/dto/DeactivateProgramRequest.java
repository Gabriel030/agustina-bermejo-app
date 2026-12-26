package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record DeactivateProgramRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(min = 10, max = 500) String reason) {
}
