package com.red_escuela.backend.identity.dto;

public record AuthTokens(String accessToken, String refreshToken, long expiresIn, boolean mustChangePassword,
                         boolean relockEnabled) {

    public AuthTokens(String accessToken, String refreshToken, long expiresIn, boolean mustChangePassword) {
        this(accessToken, refreshToken, expiresIn, mustChangePassword, false);
    }

    public AuthTokens(String accessToken, String refreshToken, long expiresIn) {
        this(accessToken, refreshToken, expiresIn, false);
    }
}
