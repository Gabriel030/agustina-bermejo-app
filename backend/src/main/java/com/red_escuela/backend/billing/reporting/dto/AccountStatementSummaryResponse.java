package com.red_escuela.backend.billing.reporting.dto;

import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record AccountStatementSummaryResponse(@Schema(pattern = "^\\d{4}-\\d{2}$") String month, List<CollectedAmount> collected, List<Money> overdueDebt, int studentsWithOverdue,
                                              int blockedStudents, int issuedInvoices) {

    public record CollectedAmount(Money amount, int payments) {
    }
}
