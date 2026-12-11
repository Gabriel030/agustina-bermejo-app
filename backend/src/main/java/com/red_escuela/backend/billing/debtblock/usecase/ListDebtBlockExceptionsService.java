package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockExceptionManager;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class ListDebtBlockExceptionsService implements ListDebtBlockExceptionsUseCase {

    private final DebtBlockExceptionManager collaborator;

    public ListDebtBlockExceptionsService(DebtBlockExceptionManager collaborator) {
        this.collaborator = collaborator;
    }

    @Override
    public List<DebtBlockExceptionResponse> listDebtBlockExceptions(Long studentId) {
        return collaborator.list(studentId);
    }
}
