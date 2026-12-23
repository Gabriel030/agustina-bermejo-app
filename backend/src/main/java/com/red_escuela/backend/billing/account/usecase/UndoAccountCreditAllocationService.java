package com.red_escuela.backend.billing.account.usecase;

import com.red_escuela.backend.billing.account.service.CurrentAccountActorResolver;
import com.red_escuela.backend.billing.operation.AuthorizationPendingException;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.payment.operation.UndoAccountCreditAllocationCommand;
import com.red_escuela.backend.billing.payment.operation.UndoAccountCreditAllocationOperation;
import com.red_escuela.backend.billing.payment.operation.UndoneAccountCreditAllocation;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;

import java.time.Clock;
import java.time.LocalDate;

@UseCase
public class UndoAccountCreditAllocationService implements UndoAccountCreditAllocationUseCase {
    private final BillingOperationPipeline pipeline;
    private final UndoAccountCreditAllocationOperation operation;
    private final CurrentAccountActorResolver actorResolver;
    private final Clock clock;

    public UndoAccountCreditAllocationService(BillingOperationPipeline pipeline, UndoAccountCreditAllocationOperation operation,
                                              CurrentAccountActorResolver actorResolver, Clock clock) {
        this.pipeline = pipeline;
        this.operation = operation;
        this.actorResolver = actorResolver;
        this.clock = clock;
    }

    @Override
    public UndoneAccountCreditAllocation undoAllocation(Long studentId, Long allocationId, String reason) {
        StatusChangeActor actor = actorResolver.resolveCurrentPersonAsActor();
        LocalDate businessDate = LocalDate.now(clock);
        return pipeline.runOperation(operation, new UndoAccountCreditAllocationCommand(studentId, allocationId, reason, businessDate, actor))
                .resultOrThrowIfAwaitingAuthorization(AuthorizationPendingException::new);
    }
}
