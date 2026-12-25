package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionCommand;
import org.springframework.stereotype.Component;

@Component
public class GrantDebtBlockExceptionCommandFactory {

    private final BillingActorResolver actorResolver;

    public GrantDebtBlockExceptionCommandFactory(BillingActorResolver actorResolver) {
        this.actorResolver = actorResolver;
    }

    public GrantDebtBlockExceptionCommand buildForCurrentUser(Long studentId, GrantDebtBlockExceptionRequest request) {
        return new GrantDebtBlockExceptionCommand(studentId, request.context(), request.termId(), request.reason().trim(), actorResolver.currentPersonId(),
                actorResolver.currentActorAppliesRefundsAndDebtBlocksWithoutApproval());
    }
}
