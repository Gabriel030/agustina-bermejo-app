package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.exception.ProspectListSortInvalidException;

import java.util.Arrays;

public record MyTaskSort(Column column, SortDirection direction) {

    public enum Column {
        DUE_DATE("dueDate"),
        PROSPECT_NAME("prospectName"),
        DESCRIPTION("description"),
        CREATED_AT("createdAt");

        private final String apiName;

        Column(String apiName) {
            this.apiName = apiName;
        }
    }

    public static MyTaskSort defaultSort() {
        return new MyTaskSort(Column.DUE_DATE, SortDirection.ASC);
    }

    public static MyTaskSort parse(String raw) {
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
        return new MyTaskSort(column, direction);
    }
}
