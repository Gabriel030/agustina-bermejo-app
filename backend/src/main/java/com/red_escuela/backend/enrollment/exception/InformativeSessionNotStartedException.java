package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class InformativeSessionNotStartedException extends UnprocessableEntityException {
    public InformativeSessionNotStartedException(Long sessionId) {
        super("La charla informativa " + sessionId + " todavía no comenzó");
    }
}
