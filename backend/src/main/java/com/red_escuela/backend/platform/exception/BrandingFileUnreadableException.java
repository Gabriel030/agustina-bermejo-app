package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class BrandingFileUnreadableException extends BadRequestException {

    private static final String MESSAGE = "No pudimos leer el archivo.";

    private BrandingFileUnreadableException(Throwable cause) {
        super(MESSAGE, cause);
    }

    public static BrandingFileUnreadableException of(Throwable cause) {
        return new BrandingFileUnreadableException(cause);
    }
}
