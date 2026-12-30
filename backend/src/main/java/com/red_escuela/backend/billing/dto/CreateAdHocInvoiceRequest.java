package com.red_escuela.backend.billing.dto;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.validation.PositiveMoney;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

public record CreateAdHocInvoiceRequest(
        @NotNull FeeType feeType,
        @NotNull @PositiveMoney Money amount,
        @NotNull LocalDate dueDate,
        @NotBlank String description,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long subjectId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long examBoardRegistrationId) {
}
