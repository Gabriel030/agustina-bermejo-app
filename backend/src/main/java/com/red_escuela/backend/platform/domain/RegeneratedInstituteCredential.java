package com.red_escuela.backend.platform.domain;

public record RegeneratedInstituteCredential(Long instituteId, String credential) {

    @Override
    public String toString() {
        return "RegeneratedInstituteCredential[instituteId=" + instituteId + "]";
    }
}
