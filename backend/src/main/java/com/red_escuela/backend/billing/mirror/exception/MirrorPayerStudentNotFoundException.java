package com.red_escuela.backend.billing.mirror.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class MirrorPayerStudentNotFoundException extends NotFoundException {

    public MirrorPayerStudentNotFoundException() {
        super("No existe un alumno con ese documento");
    }
}
