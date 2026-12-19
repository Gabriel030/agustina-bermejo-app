package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ReportsErrorDetails;
import com.red_escuela.backend.shared.exception.TooManyRequestsException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

public class RegistrantEmailResendTooSoonException extends TooManyRequestsException implements ReportsErrorDetails {
    private final LocalDateTime nextResendAt;
    private final Duration retryAfter;

    public RegistrantEmailResendTooSoonException(LocalDateTime nextResendAt, Duration retryAfter) {
        super("Ya se envió el enlace de verificación hace poco, esperá hasta que se cumpla el plazo para reenviarlo");
        this.nextResendAt = nextResendAt;
        this.retryAfter = retryAfter;
    }

    @Override
    public Duration retryAfter() {
        return retryAfter == null ? super.retryAfter() : retryAfter;
    }

    @Override
    public Map<String, Object> details() {
        return nextResendAt == null ? Map.of() : Map.of("nextResendAt", nextResendAt.toString());
    }
}
