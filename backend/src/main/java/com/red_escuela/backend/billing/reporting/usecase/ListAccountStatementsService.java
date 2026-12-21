package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.AccountStatementPageQuery;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementPageResponse;
import com.red_escuela.backend.billing.reporting.service.AccountStatementReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListAccountStatementsService implements ListAccountStatementsUseCase {

    private final AccountStatementReader accountStatementReader;

    public ListAccountStatementsService(AccountStatementReader accountStatementReader) {
        this.accountStatementReader = accountStatementReader;
    }

    @Override
    public AccountStatementPageResponse list(ListAccountStatementsCommand command) {
        return accountStatementReader.readPage(new AccountStatementPageQuery(command.status(), command.search(), command.career(), command.sortBy(),
                command.sortDirection(), command.page(), command.size()));
    }
}
