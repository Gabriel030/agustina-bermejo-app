package com.red_escuela.backend.billing.debtblock.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RevokeDebtBlockExceptionRequest(@NotBlank @Size(max = 500) String reason) {
}
