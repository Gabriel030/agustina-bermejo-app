package com.red_escuela.backend.identity.dto;

public record MfaVerification(AuthTokens tokens, Integer remainingRecoveryCodes) {
}
