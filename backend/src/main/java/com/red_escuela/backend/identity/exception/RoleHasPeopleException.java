package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.Map;

public class RoleHasPeopleException extends ConflictException implements ReportsErrorDetails {
    private final Long personCount;

    public RoleHasPeopleException(String role, long personCount) {
        super("No se puede hacer con el rol " + role + " porque tiene " + personCount + " persona(s) asignada(s)");
        this.personCount = personCount;
    }

    @Override
    public Map<String, Object> details() {
        return personCount == null ? Map.of() : Map.of("personCount", personCount);
    }
}
