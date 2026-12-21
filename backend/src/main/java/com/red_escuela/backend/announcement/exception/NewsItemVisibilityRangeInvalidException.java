package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class NewsItemVisibilityRangeInvalidException extends BadRequestException {

    public NewsItemVisibilityRangeInvalidException() {
        super("La fecha «hasta» no puede ser anterior a «desde».");
    }
}
