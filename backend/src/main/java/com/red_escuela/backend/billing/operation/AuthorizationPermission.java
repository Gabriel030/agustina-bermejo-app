package com.red_escuela.backend.billing.operation;

public enum AuthorizationPermission {
    DECIDE_AUTHORIZATION_REQUEST("billing.decide_authorization_request");

    private final String code;

    AuthorizationPermission(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
