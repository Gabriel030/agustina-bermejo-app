package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.dto.MfaEnrollment;
import com.red_escuela.backend.identity.dto.MfaCodeRequest;
import com.red_escuela.backend.identity.dto.MfaDisableRequest;
import com.red_escuela.backend.identity.dto.MfaEnrollmentConfirmResponse;
import com.red_escuela.backend.identity.dto.MfaEnrollmentStartRequest;
import com.red_escuela.backend.identity.dto.MfaEnrollmentStartResponse;
import com.red_escuela.backend.identity.dto.MfaSelfEnrollmentStartRequest;
import com.red_escuela.backend.identity.dto.MfaStatusResponse;
import com.red_escuela.backend.identity.dto.MfaVerification;
import com.red_escuela.backend.identity.dto.MfaVerifyRequest;
import com.red_escuela.backend.identity.dto.MfaVerifyResponse;
import com.red_escuela.backend.identity.dto.RecoveryCodesResponse;
import com.red_escuela.backend.identity.exception.RateLimitExceededException;
import com.red_escuela.backend.identity.infrastructure.MfaRateLimiter;
import com.red_escuela.backend.identity.infrastructure.RefreshCookieSession;
import com.red_escuela.backend.identity.usecase.auth.MfaUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MfaController {
    private final MfaUseCase mfaUseCase;
    private final MfaRateLimiter mfaRateLimiter;
    private final RefreshCookieSession refreshCookieSession;
    private final CurrentActorFinder currentActorFinder;

    public MfaController(MfaUseCase mfaUseCase, MfaRateLimiter mfaRateLimiter, RefreshCookieSession refreshCookieSession,
                         CurrentActorFinder currentActorFinder) {
        this.mfaUseCase = mfaUseCase;
        this.mfaRateLimiter = mfaRateLimiter;
        this.refreshCookieSession = refreshCookieSession;
        this.currentActorFinder = currentActorFinder;
    }

    @PostMapping("/auth/mfa/verify")
    public ResponseEntity<MfaVerifyResponse> verify(@Valid @RequestBody MfaVerifyRequest request, HttpServletRequest httpRequest) {
        consumeIpBudget(httpRequest);
        MfaVerification verification = mfaUseCase.verify(request.challenge(), request.code());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookieSession.issuedCookie(verification.tokens().refreshToken()))
                .body(new MfaVerifyResponse(verification.tokens().accessToken(), verification.tokens().expiresIn(), verification.remainingRecoveryCodes()));
    }

    @PostMapping("/auth/mfa/enrollment/start")
    public MfaEnrollmentStartResponse startEnrollment(@Valid @RequestBody MfaEnrollmentStartRequest request, HttpServletRequest httpRequest) {
        consumeIpBudget(httpRequest);
        return mfaUseCase.startEnrollment(request.challenge());
    }

    @PostMapping("/auth/mfa/enrollment/confirm")
    public ResponseEntity<MfaEnrollmentConfirmResponse> confirmEnrollment(@Valid @RequestBody MfaVerifyRequest request, HttpServletRequest httpRequest) {
        consumeIpBudget(httpRequest);
        MfaEnrollment enrollment = mfaUseCase.confirmEnrollment(request.challenge(), request.code());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookieSession.issuedCookie(enrollment.tokens().refreshToken()))
                .body(new MfaEnrollmentConfirmResponse(enrollment.tokens().accessToken(), enrollment.tokens().expiresIn(), enrollment.recoveryCodes()));
    }

    @GetMapping("/me/mfa")
    public MfaStatusResponse status() {
        return mfaUseCase.status(currentActorFinder.currentPersonId());
    }

    @PostMapping("/me/mfa/enrollment/start")
    public MfaEnrollmentStartResponse startSelfEnrollment(@Valid @RequestBody MfaSelfEnrollmentStartRequest request, HttpServletRequest httpRequest) {
        consumeIpBudget(httpRequest);
        return mfaUseCase.startSelfEnrollment(currentActorFinder.currentPersonId(), request.currentPassword());
    }

    @PostMapping("/me/mfa/enrollment/confirm")
    public RecoveryCodesResponse confirmSelfEnrollment(@Valid @RequestBody MfaCodeRequest request, HttpServletRequest httpRequest) {
        consumeIpBudget(httpRequest);
        return new RecoveryCodesResponse(mfaUseCase.confirmSelfEnrollment(currentActorFinder.currentPersonId(), request.code()));
    }

    @PostMapping("/me/mfa/disable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disable(@Valid @RequestBody MfaDisableRequest request, HttpServletRequest httpRequest) {
        consumeIpBudget(httpRequest);
        mfaUseCase.disable(currentActorFinder.currentPersonId(), request.currentPassword(), request.code());
    }

    @PostMapping("/me/mfa/recovery-codes/regenerate")
    public RecoveryCodesResponse regenerateRecoveryCodes(@Valid @RequestBody MfaCodeRequest request, HttpServletRequest httpRequest) {
        consumeIpBudget(httpRequest);
        return new RecoveryCodesResponse(mfaUseCase.regenerateRecoveryCodes(currentActorFinder.currentPersonId(), request.code()));
    }

    private void consumeIpBudget(HttpServletRequest httpRequest) {
        if (!mfaRateLimiter.tryConsume(httpRequest.getRemoteAddr())) {
            throw new RateLimitExceededException("Demasiados intentos, esperá un momento antes de reintentar");
        }
    }

}
