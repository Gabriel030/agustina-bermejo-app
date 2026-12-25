package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionRequestStateResponse;
import com.red_escuela.backend.shared.module.DebtBlockContext;

public interface GetDebtBlockExceptionRequestStateUseCase {

    DebtBlockExceptionRequestStateResponse getDebtBlockExceptionRequestState(DebtBlockContext context, Long termId);
}
