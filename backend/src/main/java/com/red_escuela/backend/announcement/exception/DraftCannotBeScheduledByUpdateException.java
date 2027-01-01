package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DraftCannotBeScheduledByUpdateException extends ConflictException {

    public DraftCannotBeScheduledByUpdateException(Long announcementId) {
        super("El aviso " + announcementId + " es un borrador: programalo desde Publicar.");
    }
}
