package com.red_escuela.backend.billing.run.dto;

import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationLine;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationPreviewResult;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationSkipReason;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDateTime;
import java.util.List;

public record MonthlyRunCancellationPreviewResponse(Long previewId, Long monthlyInvoiceRunId, LocalDateTime expiresAt, int cancellableCount, int skippedCount,
                                                    Money cancellableTotal, List<Line> cancellable, List<Line> skipped) {

    public record Line(Long invoiceId, String invoiceNumber, Money outstandingAmount, MonthlyRunCancellationSkipReason skipReason) {

        static Line of(MonthlyRunCancellationLine line) {
            return new Line(line.invoiceId(), line.invoiceNumber(), line.outstandingAmount().value(), line.skipReason());
        }
    }

    public static MonthlyRunCancellationPreviewResponse of(MonthlyRunCancellationPreviewResult result) {
        List<Line> cancellable = result.lines().stream().filter(MonthlyRunCancellationLine::cancellable).map(Line::of).toList();
        List<Line> skipped = result.lines().stream().filter(line -> !line.cancellable()).map(Line::of).toList();
        Money total = cancellable.stream().map(Line::outstandingAmount).reduce(Money::plus).orElse(Money.zero(Currency.ARS));
        return new MonthlyRunCancellationPreviewResponse(result.preview().getId(), result.preview().getMonthlyInvoiceRunId(), result.preview().getExpiresAt(), cancellable.size(),
                skipped.size(), total, cancellable, skipped);
    }
}
