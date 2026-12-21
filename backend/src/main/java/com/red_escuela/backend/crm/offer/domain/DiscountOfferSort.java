package com.red_escuela.backend.crm.offer.domain;

import com.red_escuela.backend.crm.budget.domain.SortDirection;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferSortInvalidException;

import java.util.Arrays;

public record DiscountOfferSort(Column column, SortDirection direction) {

    public enum Column {
        REQUESTED_AT("requestedAt", "o.requested_at"),
        COST("cost", "o.estimated_cost"),
        STATUS("status", "o.status"),
        CATEGORY("category", "o.category"),
        EXPIRES_AT("expiresAt", "o.expires_at");

        private final String apiName;
        private final String sql;

        Column(String apiName, String sql) {
            this.apiName = apiName;
            this.sql = sql;
        }

        public String sql() {
            return sql;
        }
    }

    public static DiscountOfferSort defaultSort() {
        return new DiscountOfferSort(Column.REQUESTED_AT, SortDirection.DESC);
    }

    public static DiscountOfferSort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return defaultSort();
        }
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw new DiscountOfferSortInvalidException(raw);
        }
        Column column = Arrays.stream(Column.values()).filter(candidate -> candidate.apiName.equals(parts[0].trim()))
                .findFirst().orElseThrow(() -> new DiscountOfferSortInvalidException(raw));
        SortDirection direction = parts.length == 1 ? SortDirection.ASC : SortDirection.parse(parts[1].trim());
        if (direction == null) {
            throw new DiscountOfferSortInvalidException(raw);
        }
        return new DiscountOfferSort(column, direction);
    }
}
