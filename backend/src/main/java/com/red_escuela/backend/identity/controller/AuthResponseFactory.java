package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.AuthResponse;
import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.MfaChallengeResponse;
import com.red_escuela.backend.identity.exception.MfaChallengeRequiredException;
import com.red_escuela.backend.identity.infrastructure.RefreshCookieSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class AuthResponseFactory {
    private final RefreshCookieSession refreshCookieSession;

    public AuthResponseFactory(RefreshCookieSession refreshCookieSession) {
        this.refreshCookieSession = refreshCookieSession;
    }

    public ResponseEntity<AuthResponse> withRefreshCookie(HttpStatus status, AuthTokens tokens) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, refreshCookieSession.issuedCookie(tokens.refreshToken()))
                .body(AuthResponse.from(tokens));
    }

    public ResponseEntity<MfaChallengeResponse> mfaChallenge(MfaChallengeRequiredException required) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new MfaChallengeResponse(required.challenge(), required.enrollmentRequired(), required.expiresIn()));
    }
}
