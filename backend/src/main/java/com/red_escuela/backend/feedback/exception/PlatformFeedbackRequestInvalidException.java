package com.red_escuela.backend.feedback.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.Map;

public class PlatformFeedbackRequestInvalidException extends BadRequestException implements ReportsErrorDetails {
    private final String field;

    private PlatformFeedbackRequestInvalidException(String field) {
        super("Pedido inválido sobre la bandeja de feedback: " + field);
        this.field = field;
    }

    public static PlatformFeedbackRequestInvalidException ofField(String field) {
        return new PlatformFeedbackRequestInvalidException(field);
    }

    @Override
    public Map<String, Object> details() {
        return field == null ? Map.of() : Map.of("field", field);
    }
}
