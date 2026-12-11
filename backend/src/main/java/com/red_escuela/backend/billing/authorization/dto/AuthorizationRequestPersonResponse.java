package com.red_escuela.backend.billing.authorization.dto;


import java.util.List;
import java.util.Map;

public record AuthorizationRequestPersonResponse(Long id, String name, List<String> roles) {

    public static AuthorizationRequestPersonResponse of(Long personId, Map<Long, String> names, List<String> roles) {
        return personId == null ? null : new AuthorizationRequestPersonResponse(personId, names.get(personId), roles);
    }
}
