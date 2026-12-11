package com.red_escuela.backend.billing.examdebtcap.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeExamDebtCapRequest(
        @NotNull Boolean enabled,
        @NotNull @Min(0) @Max(120) Integer maxOverdueInstallments,
        @NotBlank @Size(max = 500) String reason) {
}
