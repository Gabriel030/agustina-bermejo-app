package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record WithdrawEnrollmentRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "La baja rige desde hoy: si viene una fecha, solo se acepta la de hoy") LocalDate effectiveDate,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Motivo de la baja (10 a 500 caracteres)") String reason) {

    public WithdrawEnrollmentRequest(LocalDate effectiveDate) {
        this(effectiveDate, null);
    }
}
