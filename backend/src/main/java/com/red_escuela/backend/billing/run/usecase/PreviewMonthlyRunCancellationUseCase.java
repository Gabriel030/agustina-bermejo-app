package com.red_escuela.backend.billing.run.usecase;

import com.red_escuela.backend.billing.run.dto.MonthlyRunCancellationPreviewResponse;

public interface PreviewMonthlyRunCancellationUseCase {
    MonthlyRunCancellationPreviewResponse previewCancellationOfRun(Long monthlyRunId);
}
