package com.red_escuela.backend.billing.run.domain;

import java.time.LocalDateTime;
import java.util.List;

public record MonthlyRunCancellationOutcome(Long previewId, Long monthlyInvoiceRunId, LocalDateTime executedAt, List<Long> cancelledInvoiceIds, List<Long> creditNoteIds,
                                            int skippedCount, boolean replayed) {

    public MonthlyRunCancellationOutcome {
        cancelledInvoiceIds = List.copyOf(cancelledInvoiceIds);
        creditNoteIds = List.copyOf(creditNoteIds);
    }

    public static MonthlyRunCancellationOutcome of(MonthlyRunCancellationPreview preview, boolean replayed) {
        return new MonthlyRunCancellationOutcome(preview.getId(), preview.getMonthlyInvoiceRunId(), preview.getExecutedAt(), preview.getCancelledInvoiceIds(),
                preview.getCreditNoteIds(), preview.getSkippedCount(), replayed);
    }
}
