package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.exception.StudentListSortInvalidException;
import org.springframework.data.domain.Sort;

import java.util.Arrays;

public record StudentSort(Column column, boolean descending) {

    public enum Column {
        LASTNAME("lastname", "person.lastname", "person.name"),
        LEGAJO("legajo", "person.file");

        private final String apiName;
        private final String[] properties;

        Column(String apiName, String... properties) {
            this.apiName = apiName;
            this.properties = properties;
        }
    }

    public static StudentSort defaultSort() {
        return new StudentSort(Column.LASTNAME, false);
    }

    public static StudentSort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return defaultSort();
        }
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw new StudentListSortInvalidException(raw);
        }
        Column column = Arrays.stream(Column.values()).filter(candidate -> candidate.apiName.equals(parts[0].trim()))
                .findFirst().orElseThrow(() -> new StudentListSortInvalidException(raw));
        boolean descending = parts.length == 2 && directionIsDescending(parts[1].trim(), raw);
        return new StudentSort(column, descending);
    }

    private static boolean directionIsDescending(String direction, String raw) {
        if ("desc".equalsIgnoreCase(direction)) {
            return true;
        }
        if ("asc".equalsIgnoreCase(direction)) {
            return false;
        }
        throw new StudentListSortInvalidException(raw);
    }

    public Sort toSort() {
        Sort.Direction direction = descending ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, column.properties).and(Sort.by("id"));
    }
}
