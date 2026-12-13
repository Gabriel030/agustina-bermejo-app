package com.red_escuela.backend.billing.debtblock.usecase;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;

public interface GrantDebtBlockExceptionUseCase {

    BillingOperationOutcome<DebtBlockExceptionResponse> grantOrRequestDebtBlockException(Long studentId, GrantDebtBlockExceptionRequest request);
}
