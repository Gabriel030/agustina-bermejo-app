package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;

public interface GrantDebtBlockExceptionUseCase {
    DebtBlockExceptionResponse grantDebtBlockException(Long studentId, GrantDebtBlockExceptionRequest request);
}
