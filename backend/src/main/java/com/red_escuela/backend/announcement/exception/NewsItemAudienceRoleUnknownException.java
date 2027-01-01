package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class NewsItemAudienceRoleUnknownException extends BadRequestException {

    public NewsItemAudienceRoleUnknownException() {
        super("Uno de los roles elegidos no existe.");
    }
}
