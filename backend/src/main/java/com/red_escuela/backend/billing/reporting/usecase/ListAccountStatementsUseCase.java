package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.dto.AccountStatementPageResponse;

public interface ListAccountStatementsUseCase {
    AccountStatementPageResponse list(ListAccountStatementsCommand command);
}
