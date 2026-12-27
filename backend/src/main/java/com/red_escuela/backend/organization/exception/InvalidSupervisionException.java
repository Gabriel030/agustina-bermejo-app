package com.red_escuela.backend.organization.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidSupervisionException extends BadRequestException {

    private static final String SELF_SUPERVISION_FORMAT = "La persona %d no puede estar a cargo de sí misma";
    private static final String CYCLE_FORMAT = "Asignar a %d como supervisor de %d crearía un ciclo en el organigrama";
    private static final String TOO_DEEP_FORMAT = "El organigrama no admite más de %d niveles";

    private InvalidSupervisionException(String message) {
        super(message);
    }

    public static InvalidSupervisionException selfSupervision(Long personId) {
        return new InvalidSupervisionException(String.format(SELF_SUPERVISION_FORMAT, personId));
    }

    public static InvalidSupervisionException cycle(Long personId, Long supervisorId) {
        return new InvalidSupervisionException(String.format(CYCLE_FORMAT, supervisorId, personId));
    }

    public static InvalidSupervisionException tooDeep(int maxLevels) {
        return new InvalidSupervisionException(String.format(TOO_DEEP_FORMAT, maxLevels));
    }
}
