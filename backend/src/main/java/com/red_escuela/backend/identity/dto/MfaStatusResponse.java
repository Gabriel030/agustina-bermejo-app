package com.red_escuela.backend.identity.dto;

public record MfaStatusResponse(boolean available, boolean required, boolean enabled, int remainingRecoveryCodes, int totalRecoveryCodes) {
}
