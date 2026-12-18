package com.red_escuela.backend.identity.dto;

import org.springframework.lang.Nullable;

public record MfaVerifyResponse(String accessToken, long expiresIn, @Nullable Integer remainingRecoveryCodes) {
}
