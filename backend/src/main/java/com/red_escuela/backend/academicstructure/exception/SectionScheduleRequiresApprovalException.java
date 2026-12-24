package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class SectionScheduleRequiresApprovalException extends ConflictException {

    private static final String MESSAGE_FORMAT =
            "El horario de la comisión %d pertenece a un ciclo aprobado y solo se cambia con un pedido de modificación";

    private SectionScheduleRequiresApprovalException(Long sectionId) {
        super(MESSAGE_FORMAT.formatted(sectionId));
    }

    public static SectionScheduleRequiresApprovalException of(Long sectionId) {
        return new SectionScheduleRequiresApprovalException(sectionId);
    }
}
