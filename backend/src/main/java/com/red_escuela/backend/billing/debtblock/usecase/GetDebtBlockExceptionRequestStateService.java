package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionRequestStateResponse;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockExceptionRequestStateReader;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.module.DebtBlockContext;

@UseCase
public class GetDebtBlockExceptionRequestStateService implements GetDebtBlockExceptionRequestStateUseCase {

    private final CurrentActorFinder currentActorFinder;
    private final DebtBlockExceptionRequestStateReader stateReader;

    public GetDebtBlockExceptionRequestStateService(CurrentActorFinder currentActorFinder, DebtBlockExceptionRequestStateReader stateReader) {
        this.currentActorFinder = currentActorFinder;
        this.stateReader = stateReader;
    }

    @Override
    public DebtBlockExceptionRequestStateResponse getDebtBlockExceptionRequestState(DebtBlockContext context, Long termId) {
        Long studentId = currentActorFinder.currentStudentId();
        return DebtBlockExceptionRequestStateResponse.from(stateReader.readStateOf(studentId, context, termId));
    }
}
