package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.exception.ProspectListSortInvalidException;

import java.util.Arrays;

public record ProspectContactSort(Column column, SortDirection direction) {

    public enum Column {
        PROSPECT_NAME("prospectName"),
        TYPE("type"),
        NOTE("note"),
        AUTHOR("author"),
        CREATED_AT("createdAt");

        private final String apiName;

        Column(String apiName) {
            this.apiName = apiName;
        }
    }

    public static ProspectContactSort defaultSort() {
        return new ProspectContactSort(Column.CREATED_AT, SortDirection.DESC);
    }

    public static ProspectContactSort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return defaultSort();
        }
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw new ProspectListSortInvalidException(raw);
        }
        Column column = Arrays.stream(Column.values()).filter(candidate -> candidate.apiName.equals(parts[0].trim()))
                .findFirst().orElseThrow(() -> new ProspectListSortInvalidException(raw));
        SortDirection direction = parts.length == 1 ? SortDirection.ASC : SortDirection.parse(parts[1].trim());
        if (direction == null) {
            throw new ProspectListSortInvalidException(raw);
        }
        return new ProspectContactSort(column, direction);
    }
}
