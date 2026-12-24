package com.red_escuela.backend.identity.api;

public record PersonBillingIdentity(Long personId, Long studentId, String fullName, String dni, boolean minor) {
}
