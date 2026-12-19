package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class InformativeSessionRegistrantNotFoundException extends NotFoundException {
    public InformativeSessionRegistrantNotFoundException(Long sessionId, Long registrantId) {
        super("No existe el inscripto " + registrantId + " en la charla informativa " + sessionId);
    }
}
