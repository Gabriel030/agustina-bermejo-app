package com.red_escuela.backend.shared.exception;

public abstract class UnsupportedMediaTypeException extends RuntimeException {
    protected UnsupportedMediaTypeException() {
        super();
    }

    protected UnsupportedMediaTypeException(String message) {
        super(message);
    }
}
