package com.red_escuela.backend.feedback.domain;

import com.red_escuela.backend.feedback.exception.PlatformFeedbackRequestInvalidException;

import java.util.Locale;
import java.util.Map;

public record PlatformFeedbackSort(String property, boolean ascending) {

    private static final Map<String, String> PROPERTIES_BY_NAME = Map.of(
            "submittedat", "submittedAt",
            "receivedat", "receivedAt",
            "status", "status",
            "title", "title");

    public static PlatformFeedbackSort newestFirst() {
        return new PlatformFeedbackSort("submittedAt", false);
    }

    public static PlatformFeedbackSort parse(String rawSort) {
        if (rawSort == null || rawSort.isBlank()) {
            return newestFirst();
        }
        String[] parts = rawSort.strip().split(",", -1);
        String property = PROPERTIES_BY_NAME.get(parts[0].strip().toLowerCase(Locale.ROOT));
        if (property == null || parts.length > 2) {
            throw PlatformFeedbackRequestInvalidException.ofField("sort");
        }
        return new PlatformFeedbackSort(property, directionIsAscending(parts));
    }

    private static boolean directionIsAscending(String[] parts) {
        if (parts.length == 1 || parts[1].isBlank()) {
            return false;
        }
        String direction = parts[1].strip().toLowerCase(Locale.ROOT);
        return switch (direction) {
            case "asc" -> true;
            case "desc" -> false;
            default -> throw PlatformFeedbackRequestInvalidException.ofField("sort");
        };
    }
}
