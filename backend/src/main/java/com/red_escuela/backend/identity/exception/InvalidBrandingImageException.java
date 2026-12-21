package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidBrandingImageException extends BadRequestException {
    public InvalidBrandingImageException(String reason) {
        super(reason);
    }
}
