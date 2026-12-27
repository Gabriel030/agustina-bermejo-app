package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionPendingAuthorizationResponse;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.RequestDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionCommand;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionOperation;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockExceptionRequestValidator;
import com.red_escuela.backend.billing.debtblock.service.StudentDebtBlockExceptionRequestCommandFactory;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestDebtBlockExceptionService implements RequestDebtBlockExceptionUseCase {

    private final BillingOperationPipeline pipeline;
    private final GrantDebtBlockExceptionOperation operation;
    private final StudentDebtBlockExceptionRequestCommandFactory commandFactory;
    private final DebtBlockExceptionRequestValidator validator;

    public RequestDebtBlockExceptionService(BillingOperationPipeline pipeline, GrantDebtBlockExceptionOperation operation,
                                            StudentDebtBlockExceptionRequestCommandFactory commandFactory, DebtBlockExceptionRequestValidator validator) {
        this.pipeline = pipeline;
        this.operation = operation;
        this.commandFactory = commandFactory;
        this.validator = validator;
    }

    @Override
    public DebtBlockExceptionPendingAuthorizationResponse requestDebtBlockException(RequestDebtBlockExceptionRequest request) {
        GrantDebtBlockExceptionCommand command = commandFactory.buildForCurrentStudent(request);
        validator.requireRequestable(command);
        BillingOperationOutcome<DebtBlockExceptionResponse> outcome = pipeline.runOperation(operation, command);
        return switch (outcome) {
            case BillingOperationOutcome.AwaitingAuthorization<DebtBlockExceptionResponse> awaiting ->
                    new DebtBlockExceptionPendingAuthorizationResponse(awaiting.authorizationRequestId());
            case BillingOperationOutcome.Processed<DebtBlockExceptionResponse> processed ->
                    throw new IllegalStateException("A student request must wait for the Director, but the exception was granted directly");
        };
    }
}
