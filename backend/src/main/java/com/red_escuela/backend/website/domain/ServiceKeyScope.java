package com.red_escuela.backend.website.domain;

public enum ServiceKeyScope {
    CATALOG_READ("catalog:read"),
    INTAKE_WRITE("intake:write");

    private final String authority;

    ServiceKeyScope(String authority) {
        this.authority = authority;
    }

    public String authority() {
        return authority;
    }
}
