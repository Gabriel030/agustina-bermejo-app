package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

import java.time.LocalDate;

public class AnnouncementExpiryInThePastException extends ConflictException {

    public AnnouncementExpiryInThePastException(LocalDate expiresAt) {
        super("El aviso venció el " + expiresAt + ". Elegí otra fecha de vencimiento para publicarlo.");
    }
}
