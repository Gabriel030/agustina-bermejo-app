package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class PublishedNewsItemLimitReachedException extends ConflictException {

    public PublishedNewsItemLimitReachedException(int limit) {
        super("Ya hay " + limit + " novedades publicadas: retirá una antes de publicar otra.");
    }
}
