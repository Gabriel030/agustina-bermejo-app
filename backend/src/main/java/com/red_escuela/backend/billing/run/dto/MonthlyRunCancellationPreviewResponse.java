package com.red_escuela.backend.billing.run.dto;

import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationLine;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationPreviewResult;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationSkipReason;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDateTime;
import java.util.List;

public record MonthlyRunCancellationPreviewResponse(Long previewId, Long monthlyInvoiceRunId, LocalDateTime expiresAt, int cancellableCount, int skippedCount,
                                                    Money cancellableTotal, List<CancellationLineResponse> cancellable, List<CancellationLineResponse> skipped) {

    public record CancellationLineResponse(Long invoiceId, String invoiceNumber, Money outstandingAmount, MonthlyRunCancellationSkipReason skipReason) {

        static CancellationLineResponse of(MonthlyRunCancellationLine line) {
            return new CancellationLineResponse(line.invoiceId(), line.invoiceNumber(), line.outstandingAmount().value(), line.skipReason());
        }
    }

    public static MonthlyRunCancellationPreviewResponse of(MonthlyRunCancellationPreviewResult result) {
        List<CancellationLineResponse> cancellable = result.lines().stream().filter(MonthlyRunCancellationLine::cancellable).map(CancellationLineResponse::of).toList();
        List<CancellationLineResponse> skipped = result.lines().stream().filter(line -> !line.cancellable()).map(CancellationLineResponse::of).toList();
        Money total = cancellable.stream().map(CancellationLineResponse::outstandingAmount).reduce(Money::plus).orElse(Money.zero(Currency.ARS));
        return new MonthlyRunCancellationPreviewResponse(result.preview().getId(), result.preview().getMonthlyInvoiceRunId(), result.preview().getExpiresAt(), cancellable.size(),
                skipped.size(), total, cancellable, skipped);
    }
}
