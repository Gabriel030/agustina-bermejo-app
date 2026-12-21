package com.red_escuela.backend.billing.reporting.dto;

public record AccountStatementCountsResponse(long all, long blocked, long overdue, long upToDate) {
}
