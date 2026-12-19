package com.red_escuela.backend.identity.dto;

public record MfaEnrollmentStartResponse(String secret, String provisioningUri) {
}
