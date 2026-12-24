package com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot;

public enum PartialTranscriptCondition {
    APPROVED("Aprobada"),
    BY_EQUIVALENCE("Por equivalencia");

    private final String label;

    PartialTranscriptCondition(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
