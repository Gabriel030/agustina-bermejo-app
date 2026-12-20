package com.red_escuela.backend.billing.run.dto;

import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationOutcome;

import java.time.LocalDateTime;
import java.util.List;

public record MonthlyRunCancellationResponse(Long previewId, Long monthlyInvoiceRunId, LocalDateTime executedAt, int cancelledCount, List<Long> cancelledInvoiceIds,
                                             List<Long> creditNoteIds, int skippedCount, boolean replayed) {

    public static MonthlyRunCancellationResponse of(MonthlyRunCancellationOutcome outcome) {
        return new MonthlyRunCancellationResponse(outcome.previewId(), outcome.monthlyInvoiceRunId(), outcome.executedAt(), outcome.cancelledInvoiceIds().size(),
                outcome.cancelledInvoiceIds(), outcome.creditNoteIds(), outcome.skippedCount(), outcome.replayed());
    }
}
