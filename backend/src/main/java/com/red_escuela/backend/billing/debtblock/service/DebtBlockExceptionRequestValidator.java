package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.authorization.domain.FoundAuthorizationRequest;
import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestFinder;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionNotNeededException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionRequestAlreadyPendingException;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionCommand;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DebtBlockExceptionRequestValidator {

    private final DebtBlockExceptionManager manager;
    private final AuthorizationRequestFinder requestFinder;
    private final StudentDebtBlockFinder blockFinder;

    public DebtBlockExceptionRequestValidator(DebtBlockExceptionManager manager, AuthorizationRequestFinder requestFinder, StudentDebtBlockFinder blockFinder) {
        this.manager = manager;
        this.requestFinder = requestFinder;
        this.blockFinder = blockFinder;
    }

    public void requireRequestable(GrantDebtBlockExceptionCommand command) {
        manager.requireGrantable(command);
        requireNoPendingRequest(command);
        if (!blockFinder.isStudentBlockedIn(command.studentId(), command.context())) {
            throw new DebtBlockExceptionNotNeededException(command.studentId());
        }
    }

    private void requireNoPendingRequest(GrantDebtBlockExceptionCommand command) {
        List<FoundAuthorizationRequest> requests = requestFinder.findNewestFirstByPayloadFields(BillingOperationType.GRANT_DEBT_BLOCK_EXCEPTION,
                Map.of("studentId", command.studentId(), "context", command.context().name(), "termId", command.termId()));
        if (requests.stream().anyMatch(FoundAuthorizationRequest::isPending)) {
            throw new DebtBlockExceptionRequestAlreadyPendingException(command.studentId(), command.termId());
        }
    }
}
