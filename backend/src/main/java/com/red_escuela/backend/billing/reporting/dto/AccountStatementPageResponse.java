package com.red_escuela.backend.billing.reporting.dto;

import java.util.List;

public record AccountStatementPageResponse(List<AccountStatementItemResponse> items, int page, int size, long totalElements,
                                           AccountStatementCountsResponse counts, List<String> careers) {

    public AccountStatementPageResponse {
        items = List.copyOf(items);
        careers = List.copyOf(careers);
    }
}
