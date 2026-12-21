package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.validation.RequestLimits;
import com.red_escuela.backend.shared.validation.SelfValidatingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record AcademicResolutionRequest(
        @NotBlank String number,
        @NotBlank String issuer,
        @NotNull LocalDate issuedOn,
        @NotNull LocalDate effectiveFrom,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String notes,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String transitionClause,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long supersedesResolutionId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long rectifiesResolutionId) implements SelfValidatingRequest {
    public AcademicResolutionRequest {
        RequestLimits.requireMaxLength("number", number, 100);
        RequestLimits.requireMaxLength("issuer", issuer, 120);
        RequestLimits.requireMaxLength("notes", notes, 500);
        RequestLimits.requireMaxLength("transitionClause", transitionClause, 4000);
    }
}
