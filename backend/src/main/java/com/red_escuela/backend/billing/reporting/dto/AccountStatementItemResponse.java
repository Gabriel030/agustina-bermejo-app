package com.red_escuela.backend.billing.reporting.dto;

import com.red_escuela.backend.billing.reporting.domain.AccountStatementStanding;
import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record AccountStatementItemResponse(Long studentId, String fullName, String file, String dni,
                                           @Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) String careerName,
                                           int overdueInstallments,
                                           @Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) Money overdueDebt,
                                           @Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) LocalDate lastPaymentDate,
                                           AccountStatementStanding standing) {
}
