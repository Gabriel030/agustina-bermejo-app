package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.RevokeDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockExceptionManager;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeDebtBlockExceptionService implements RevokeDebtBlockExceptionUseCase {

    private final DebtBlockExceptionManager collaborator;

    public RevokeDebtBlockExceptionService(DebtBlockExceptionManager collaborator) {
        this.collaborator = collaborator;
    }

    @Override
    public DebtBlockExceptionResponse revokeDebtBlockException(Long id, RevokeDebtBlockExceptionRequest request) {
        return collaborator.revoke(id, request);
    }
}
