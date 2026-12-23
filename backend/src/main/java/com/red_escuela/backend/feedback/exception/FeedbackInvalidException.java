package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.Map;

public class FeedbackInvalidException extends BadRequestException implements ReportsErrorDetails {
    private final String field;

    private FeedbackInvalidException(String field) {
        super("Feedback inválido: " + field);
        this.field = field;
    }

    public static FeedbackInvalidException ofField(String field) {
        return new FeedbackInvalidException(field);
    }

    @Override
    public Map<String, Object> details() {
        return field == null ? Map.of() : Map.of("field", field);
    }
}
