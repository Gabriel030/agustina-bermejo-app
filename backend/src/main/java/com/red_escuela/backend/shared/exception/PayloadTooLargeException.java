package com.red_escuela.backend.shared.exception;

public abstract class PayloadTooLargeException extends RuntimeException {
    protected PayloadTooLargeException() {
        super();
    }

    protected PayloadTooLargeException(String message) {
        super(message);
    }
}
