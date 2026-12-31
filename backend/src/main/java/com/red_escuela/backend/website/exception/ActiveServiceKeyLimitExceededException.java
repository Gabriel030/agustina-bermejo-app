package com.red_escuela.backend.website.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ActiveServiceKeyLimitExceededException extends ConflictException {
    public ActiveServiceKeyLimitExceededException() {
        super("Ya hay dos claves activas con ese alcance. Revocá una antes de emitir otra.");
    }
}
