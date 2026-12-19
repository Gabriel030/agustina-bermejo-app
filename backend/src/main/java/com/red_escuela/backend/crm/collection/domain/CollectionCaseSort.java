package com.red_escuela.backend.crm.collection.domain;

import com.red_escuela.backend.crm.budget.domain.SortDirection;
import com.red_escuela.backend.crm.collection.exception.CollectionSortInvalidException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;

public record CollectionCaseSort(Column column, SortDirection direction) {

    public enum Column {
        NAME("name"),
        DAYS("days"),
        PROMISE("promise"),
        ASSIGNEE("assignee"),
        LAST_CONTACT("lastContact"),
        NEXT_TASK("nextTask");

        private final String apiName;

        Column(String apiName) {
            this.apiName = apiName;
        }
    }

    public static CollectionCaseSort defaultSort() {
        return new CollectionCaseSort(Column.DAYS, SortDirection.DESC);
    }

    public static CollectionCaseSort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return defaultSort();
        }
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw new CollectionSortInvalidException(raw);
        }
        Column column = Arrays.stream(Column.values()).filter(candidate -> candidate.apiName.equals(parts[0].trim()))
                .findFirst().orElseThrow(() -> new CollectionSortInvalidException(raw));
        SortDirection direction = parts.length == 1 ? SortDirection.ASC : SortDirection.parse(parts[1].trim());
        if (direction == null) {
            throw new CollectionSortInvalidException(raw);
        }
        return new CollectionCaseSort(column, direction);
    }

    public Comparator<CollectionCaseRow> comparator(LocalDate today) {
        Comparator<CollectionCaseRow> byColumn = switch (column) {
            case NAME -> Comparator.comparing(row -> row.studentName().toLowerCase());
            case DAYS -> Comparator.comparingInt(CollectionCaseRow::oldestDaysOverdue);
            case PROMISE -> Comparator.comparing(CollectionCaseRow::promiseState);
            case ASSIGNEE -> Comparator.comparing(row -> row.assigneeName() == null ? "" : row.assigneeName().toLowerCase());
            case LAST_CONTACT -> Comparator.comparing(row -> row.lastContactDate() == null ? LocalDate.MIN : row.lastContactDate());
            case NEXT_TASK -> Comparator.comparing(row -> row.nextTaskDueDate() == null ? LocalDate.MAX : row.nextTaskDueDate());
        };
        Comparator<CollectionCaseRow> directed = direction == SortDirection.ASC ? byColumn : byColumn.reversed();
        return directed.thenComparing(CollectionCaseRow::studentId);
    }
}
