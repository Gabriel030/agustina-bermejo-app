package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionPendingAuthorizationResponse;
import com.red_escuela.backend.billing.debtblock.dto.RequestDebtBlockExceptionRequest;

public interface RequestDebtBlockExceptionUseCase {

    DebtBlockExceptionPendingAuthorizationResponse requestDebtBlockException(RequestDebtBlockExceptionRequest request);
}
