package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.List;
import java.util.Map;

public class ShiftChangeLeavesSectionsWithoutShiftException extends ConflictException implements ReportsErrorDetails {
    private final List<String> sectionNames;

    public ShiftChangeLeavesSectionsWithoutShiftException(List<String> sectionNames) {
        super("El cambio deja sin turno a estas comisiones: " + String.join(", ", sectionNames));
        this.sectionNames = List.copyOf(sectionNames);
    }

    @Override
    public Map<String, Object> details() {
        return sectionNames == null ? Map.of() : Map.of("sectionNames", sectionNames);
    }
}
