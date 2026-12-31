package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record CreateCourseWithdrawalRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Motivo del pedido") @Size(max = 500) String reason) {
}
