package com.red_escuela.backend.identity.api;

public record PersonContactSummary(Long personId, String displayName, String email, boolean emailVerified) {
}
