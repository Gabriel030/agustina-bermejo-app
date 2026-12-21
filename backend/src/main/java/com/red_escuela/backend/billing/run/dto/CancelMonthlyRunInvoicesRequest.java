package com.red_escuela.backend.billing.run.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CancelMonthlyRunInvoicesRequest(@NotNull Long previewId, @NotNull @Size(min = 10, max = 500) String reason, @NotNull Boolean confirmed) {
}
