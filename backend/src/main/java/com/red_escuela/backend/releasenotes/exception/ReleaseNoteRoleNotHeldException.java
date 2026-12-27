package com.red_escuela.backend.releasenotes.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ReleaseNoteRoleNotHeldException extends BadRequestException {

    private static final String MESSAGE_FORMAT = "La persona %d no tiene el rol %s";

    private ReleaseNoteRoleNotHeldException(Long personId, String role) {
        super(MESSAGE_FORMAT.formatted(personId, role));
    }

    public static ReleaseNoteRoleNotHeldException of(Long personId, String role) {
        return new ReleaseNoteRoleNotHeldException(personId, role);
    }
}
