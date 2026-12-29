package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.AuthResponse;
import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.SessionUnlockCommand;
import com.red_escuela.backend.identity.dto.SessionUnlockRequest;
import com.red_escuela.backend.identity.exception.InvalidRefreshTokenException;
import com.red_escuela.backend.identity.exception.RateLimitExceededException;
import com.red_escuela.backend.identity.infrastructure.LoginRateLimiter;
import com.red_escuela.backend.identity.infrastructure.RefreshCookieSession;
import com.red_escuela.backend.identity.usecase.auth.LockSessionUseCase;
import com.red_escuela.backend.identity.usecase.auth.UnlockSessionUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class SessionRelockController {
    private final LockSessionUseCase lockSessionUseCase;
    private final UnlockSessionUseCase unlockSessionUseCase;
    private final LoginRateLimiter rateLimiter;
    private final RefreshCookieSession refreshCookieSession;
    private final AuthResponseFactory authResponseFactory;

    public SessionRelockController(LockSessionUseCase lockSessionUseCase, UnlockSessionUseCase unlockSessionUseCase,
                                   LoginRateLimiter rateLimiter, RefreshCookieSession refreshCookieSession,
                                   AuthResponseFactory authResponseFactory) {
        this.lockSessionUseCase = lockSessionUseCase;
        this.unlockSessionUseCase = unlockSessionUseCase;
        this.rateLimiter = rateLimiter;
        this.refreshCookieSession = refreshCookieSession;
        this.authResponseFactory = authResponseFactory;
    }

    @PostMapping("/lock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void lock(HttpServletRequest httpRequest) {
        refreshCookieSession.resolveToken(httpRequest, null).ifPresent(lockSessionUseCase::lock);
    }

    @PostMapping("/unlock")
    public ResponseEntity<AuthResponse> unlock(@Valid @RequestBody SessionUnlockRequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        if (!rateLimiter.tryConsumeLogin(ip)) {
            throw new RateLimitExceededException("Demasiados intentos, esperá un momento antes de reintentar");
        }
        String rawToken = refreshCookieSession.resolveToken(httpRequest, null).orElseThrow(InvalidRefreshTokenException::new);
        AuthTokens tokens = unlockSessionUseCase.unlock(new SessionUnlockCommand(rawToken, request.password(),
                request.idToken(), request.challengeId(), request.credential(), ip));
        return authResponseFactory.withRefreshCookie(HttpStatus.OK, tokens);
    }
}
