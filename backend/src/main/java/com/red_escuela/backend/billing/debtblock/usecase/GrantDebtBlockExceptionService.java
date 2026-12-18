package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionOperation;
import com.red_escuela.backend.billing.debtblock.service.GrantDebtBlockExceptionCommandFactory;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GrantDebtBlockExceptionService implements GrantDebtBlockExceptionUseCase {

    private final BillingOperationPipeline pipeline;
    private final GrantDebtBlockExceptionOperation operation;
    private final GrantDebtBlockExceptionCommandFactory commandFactory;

    public GrantDebtBlockExceptionService(BillingOperationPipeline pipeline, GrantDebtBlockExceptionOperation operation,
                                          GrantDebtBlockExceptionCommandFactory commandFactory) {
        this.pipeline = pipeline;
        this.operation = operation;
        this.commandFactory = commandFactory;
    }

    @Override
    public BillingOperationOutcome<DebtBlockExceptionResponse> grantOrRequestDebtBlockException(Long studentId, GrantDebtBlockExceptionRequest request) {
        return pipeline.runOperation(operation, commandFactory.buildForCurrentUser(studentId, request));
    }
}
