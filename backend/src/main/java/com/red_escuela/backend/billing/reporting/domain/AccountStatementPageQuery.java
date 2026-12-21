package com.red_escuela.backend.billing.reporting.domain;

public record AccountStatementPageQuery(AccountStatementStanding status, String search, String career, AccountStatementSortField sortBy,
                                        AccountStatementSortDirection sortDirection, int page, int size) {
}
