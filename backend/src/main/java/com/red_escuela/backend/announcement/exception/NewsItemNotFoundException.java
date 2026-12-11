package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class NewsItemNotFoundException extends NotFoundException {

    public NewsItemNotFoundException(Long id) {
        super("News item " + id + " not found");
    }
}
