package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import java.util.List;

public interface ListDebtBlockExceptionsUseCase {
    List<DebtBlockExceptionResponse> listDebtBlockExceptions(Long studentId);
}
