package com.red_escuela.backend.billing.usecase.latepaymentsettings;

import com.red_escuela.backend.billing.configuration.policy.CreateLatePaymentSettingsCommand;
import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.configuration.service.CreateLatePaymentSettingsOperation;
import com.red_escuela.backend.billing.dto.CreateLatePaymentSettingsRequest;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationVersion;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.AuthorizationPendingException;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateLatePaymentSettingsService implements CreateLatePaymentSettingsUseCase {

    private final BillingOperationPipeline pipeline;
    private final CreateLatePaymentSettingsOperation operation;
    private final BillingActorResolver actorResolver;

    public CreateLatePaymentSettingsService(BillingOperationPipeline pipeline, CreateLatePaymentSettingsOperation operation,
                                          BillingActorResolver actorResolver) {
        this.pipeline = pipeline;
        this.operation = operation;
        this.actorResolver = actorResolver;
    }

    @Override
    public ConfigurationVersion create(CreateLatePaymentSettingsRequest request) {
        CreateLatePaymentSettingsCommand command = new CreateLatePaymentSettingsCommand(request.gracePeriodDays(), request.dailyLateFeeRatePercent(),
                request.suspensionAfterDays(), request.suspensionAfterInvoiceCount(), request.effectiveFrom(),
                request.lateFeeChargingEnabled(), request.blockNewEnrollmentsWhenOverdue(),
                actorResolver.currentPersonId());
        return pipeline.runOperation(operation, command).resultOrThrowIfAwaitingAuthorization(AuthorizationPendingException::new);
    }
}
