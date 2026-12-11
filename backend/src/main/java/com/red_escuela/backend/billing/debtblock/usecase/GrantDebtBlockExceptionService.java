package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockExceptionManager;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GrantDebtBlockExceptionService implements GrantDebtBlockExceptionUseCase {

    private final DebtBlockExceptionManager collaborator;

    public GrantDebtBlockExceptionService(DebtBlockExceptionManager collaborator) {
        this.collaborator = collaborator;
    }

    @Override
    public DebtBlockExceptionResponse grantDebtBlockException(Long studentId, GrantDebtBlockExceptionRequest request) {
        return collaborator.grant(studentId, request);
    }
}
