package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;
import java.util.Map;

public class SyllabusUnitsWithoutTitleException extends ConflictException implements ReportsErrorDetails {
    private final Integer unitsWithoutTitle;

    public SyllabusUnitsWithoutTitleException(int unitsWithoutTitle) {
        super(unitsWithoutTitle + " unidades no tienen título: completalo antes de publicar");
        this.unitsWithoutTitle = unitsWithoutTitle;
    }

    @Override
    public Map<String, Object> details() {
        if (unitsWithoutTitle == null) {
            return Map.of();
        }
        return Map.of("unitsWithoutTitle", unitsWithoutTitle);
    }
}
