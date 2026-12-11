package com.red_escuela.backend.identity.api;

public record StudentSearchHit(Long id, String firstName, String lastName, String dni, String file, boolean withdrawn) {
}
