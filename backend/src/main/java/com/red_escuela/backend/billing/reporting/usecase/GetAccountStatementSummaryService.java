package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.dto.AccountStatementSummaryResponse;
import com.red_escuela.backend.billing.reporting.service.AccountStatementSummaryReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetAccountStatementSummaryService implements GetAccountStatementSummaryUseCase {

    private final AccountStatementSummaryReader accountStatementSummaryReader;

    public GetAccountStatementSummaryService(AccountStatementSummaryReader accountStatementSummaryReader) {
        this.accountStatementSummaryReader = accountStatementSummaryReader;
    }

    @Override
    public AccountStatementSummaryResponse get() {
        return accountStatementSummaryReader.readSummary();
    }
}
