package com.red_escuela.backend.crm.collection.dto;

import com.red_escuela.backend.crm.collection.domain.PaymentPromiseStatus;
import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaymentPromiseResponse(Long id, LocalDate promisedDate, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Money promisedAmount, PaymentPromiseStatus status,
                                     LocalDateTime registeredAt, @Nullable String registeredByName) {
}
