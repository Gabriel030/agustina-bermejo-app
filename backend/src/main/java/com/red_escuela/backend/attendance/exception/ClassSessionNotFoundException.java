package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

import java.time.LocalDate;

public class ClassSessionNotFoundException extends NotFoundException {
    public ClassSessionNotFoundException(Long id) {
        super("Clase no encontrada: " + id);
    }

    public ClassSessionNotFoundException(Long sectionId, LocalDate classDate) {
        super("No hay una clase registrada el " + classDate + " en la comisión " + sectionId);
    }
}
