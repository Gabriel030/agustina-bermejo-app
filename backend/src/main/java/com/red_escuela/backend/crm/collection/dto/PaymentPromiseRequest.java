package com.red_escuela.backend.crm.collection.dto;

import com.red_escuela.backend.shared.domain.Money;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.time.LocalDate;

public record PaymentPromiseRequest(@NotNull LocalDate promisedDate, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Money promisedAmount) {
}
