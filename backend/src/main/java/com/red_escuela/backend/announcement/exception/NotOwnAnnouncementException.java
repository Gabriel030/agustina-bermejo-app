package com.red_escuela.backend.announcement.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class NotOwnAnnouncementException extends ConflictException {
    public NotOwnAnnouncementException(Long announcementId) {
        super("Solo podés editar o eliminar los avisos que publicaste (aviso " + announcementId + ")");
    }
}
