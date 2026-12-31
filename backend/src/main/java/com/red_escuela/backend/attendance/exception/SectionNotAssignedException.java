package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class SectionNotAssignedException extends NotFoundException {
    public SectionNotAssignedException(Long sectionId) {
        super("La comisión " + sectionId + " no está entre las que tenés asignadas");
    }
}
