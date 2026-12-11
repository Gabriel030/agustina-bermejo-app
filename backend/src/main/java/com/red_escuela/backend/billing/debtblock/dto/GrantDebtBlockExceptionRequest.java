package com.red_escuela.backend.billing.debtblock.dto;

import com.red_escuela.backend.shared.module.DebtBlockContext;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GrantDebtBlockExceptionRequest(@NotNull DebtBlockContext context, @NotBlank @Size(max = 500) String reason) {
}
