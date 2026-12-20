package com.red_escuela.backend.billing.run.usecase;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.run.dto.CancelMonthlyRunInvoicesRequest;
import com.red_escuela.backend.billing.run.dto.MonthlyRunCancellationResponse;
import com.red_escuela.backend.billing.run.exception.MonthlyRunCancellationNotConfirmedException;
import com.red_escuela.backend.billing.run.service.MonthlyRunCancellationService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CancelMonthlyRunInvoicesService implements CancelMonthlyRunInvoicesUseCase {
    private final MonthlyRunCancellationService cancellationService;
    private final BillingActorResolver actorResolver;

    public CancelMonthlyRunInvoicesService(MonthlyRunCancellationService cancellationService, BillingActorResolver actorResolver) {
        this.cancellationService = cancellationService;
        this.actorResolver = actorResolver;
    }

    @Override
    public MonthlyRunCancellationResponse cancelInvoicesOfRun(Long monthlyRunId, CancelMonthlyRunInvoicesRequest request) {
        if (!Boolean.TRUE.equals(request.confirmed())) {
            throw new MonthlyRunCancellationNotConfirmedException();
        }
        return MonthlyRunCancellationResponse.of(cancellationService.execute(monthlyRunId, request.previewId(), request.reason(), actorResolver.currentPersonId()));
    }
}
