package com.red_escuela.backend.billing.run.usecase;

import com.red_escuela.backend.billing.run.dto.CancelMonthlyRunInvoicesRequest;
import com.red_escuela.backend.billing.run.dto.MonthlyRunCancellationResponse;

public interface CancelMonthlyRunInvoicesUseCase {
    MonthlyRunCancellationResponse cancelInvoicesOfRun(Long monthlyRunId, CancelMonthlyRunInvoicesRequest request);
}
