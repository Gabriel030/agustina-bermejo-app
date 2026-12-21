package com.red_escuela.backend.billing.run.usecase;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.run.dto.MonthlyRunCancellationPreviewResponse;
import com.red_escuela.backend.billing.run.service.MonthlyRunCancellationService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PreviewMonthlyRunCancellationService implements PreviewMonthlyRunCancellationUseCase {
    private final MonthlyRunCancellationService cancellationService;
    private final BillingActorResolver actorResolver;

    public PreviewMonthlyRunCancellationService(MonthlyRunCancellationService cancellationService, BillingActorResolver actorResolver) {
        this.cancellationService = cancellationService;
        this.actorResolver = actorResolver;
    }

    @Override
    public MonthlyRunCancellationPreviewResponse previewCancellationOfRun(Long monthlyRunId) {
        return MonthlyRunCancellationPreviewResponse.of(cancellationService.preview(monthlyRunId, actorResolver.currentPersonId()));
    }
}
