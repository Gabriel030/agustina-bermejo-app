package com.red_escuela.backend.billing.debtblock.operation;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockExceptionManager;
import com.red_escuela.backend.billing.operation.BillingOperation;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.shared.event.DomainEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GrantDebtBlockExceptionOperation implements BillingOperation<GrantDebtBlockExceptionCommand, DebtBlockExceptionResponse> {

    private final DebtBlockExceptionManager manager;

    public GrantDebtBlockExceptionOperation(DebtBlockExceptionManager manager) {
        this.manager = manager;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.GRANT_DEBT_BLOCK_EXCEPTION;
    }

    @Override
    public Class<GrantDebtBlockExceptionCommand> contextType() {
        return GrantDebtBlockExceptionCommand.class;
    }

    @Override
    public List<String> validationMoments() {
        return List.of();
    }

    @Override
    public List<Class<? extends DomainEvent>> publishedEventTypes() {
        return List.of();
    }

    @Override
    public void requireValidContext(GrantDebtBlockExceptionCommand command) {
        manager.requireGrantable(command);
    }

    @Override
    public DebtBlockExceptionResponse processOperation(GrantDebtBlockExceptionCommand command) {
        return manager.grant(command);
    }

    @Override
    public List<? extends DomainEvent> domainEventsOf(GrantDebtBlockExceptionCommand command, DebtBlockExceptionResponse result) {
        return List.of();
    }
}
