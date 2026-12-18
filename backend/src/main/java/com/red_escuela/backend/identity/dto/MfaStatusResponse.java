package com.red_escuela.backend.identity.dto;

public record MfaStatusResponse(boolean enabled, int remainingRecoveryCodes, int totalRecoveryCodes) {
}
