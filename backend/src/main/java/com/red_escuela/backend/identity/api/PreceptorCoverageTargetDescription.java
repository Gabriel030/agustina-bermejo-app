package com.red_escuela.backend.identity.api;

public record PreceptorCoverageTargetDescription(String name, String context, String code) {

    public PreceptorCoverageTargetDescription(String name, String context) {
        this(name, context, null);
    }
}
