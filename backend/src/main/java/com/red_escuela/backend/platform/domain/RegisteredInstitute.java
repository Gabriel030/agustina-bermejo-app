package com.red_escuela.backend.platform.domain;

public record RegisteredInstitute(InstituteOverview institute, String credential) {

    @Override
    public String toString() {
        return "RegisteredInstitute[institute=" + institute + "]";
    }
}
