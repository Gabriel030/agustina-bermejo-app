package com.red_escuela.backend.billing.debtblock.dto;

import com.red_escuela.backend.shared.module.DebtBlockContext;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestDebtBlockExceptionRequest(@NotNull DebtBlockContext context, @NotNull Long termId, @NotBlank @Size(min = 5, max = 500) String reason) {
}
