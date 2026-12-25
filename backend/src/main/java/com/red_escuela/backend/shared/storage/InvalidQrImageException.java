package com.red_escuela.backend.shared.storage;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidQrImageException extends BadRequestException {

    public InvalidQrImageException() {
        super("El QR debe ser una imagen cuadrada de al menos 200 px y hasta 2 MB");
    }
}
