package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortDirection;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortField;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementStanding;

public record ListAccountStatementsCommand(AccountStatementStanding status, String search, String career, AccountStatementSortField sortBy,
                                           AccountStatementSortDirection sortDirection, int page, int size) {
}
