package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.debtblock.dto.RequestDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionCommand;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Component;

@Component
public class StudentDebtBlockExceptionRequestCommandFactory {

    private final CurrentActorFinder currentActorFinder;

    public StudentDebtBlockExceptionRequestCommandFactory(CurrentActorFinder currentActorFinder) {
        this.currentActorFinder = currentActorFinder;
    }

    public GrantDebtBlockExceptionCommand buildForCurrentStudent(RequestDebtBlockExceptionRequest request) {
        return new GrantDebtBlockExceptionCommand(currentActorFinder.currentStudentId(), request.context(), request.termId(), request.reason().trim(),
                currentActorFinder.currentPersonId(), false);
    }
}
