package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class NewsItemAudienceRequiredException extends BadRequestException {

    public NewsItemAudienceRequiredException() {
        super("Elegí al menos un rol para publicar la novedad.");
    }
}
