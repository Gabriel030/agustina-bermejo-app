package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.exception.ProspectListSortInvalidException;

import java.util.Arrays;

public record ProspectSort(Column column, SortDirection direction) {

    public enum Column {
        NAME("name"),
        EMAIL("email"),
        REGISTERED_AT("registeredAt"),
        STAGE("stage"),
        SOURCE("source"),
        ASSIGNEE("assignee"),
        LAST_CONTACT_AT("lastContactAt"),
        NEXT_TASK_DUE_DATE("nextTaskDueDate");

        private final String apiName;

        Column(String apiName) {
            this.apiName = apiName;
        }

        public String apiName() {
            return apiName;
        }
    }

    public static ProspectSort defaultSort() {
        return new ProspectSort(Column.NAME, SortDirection.ASC);
    }

    public static ProspectSort parse(String raw) {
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
        return new ProspectSort(column, direction);
    }
}
