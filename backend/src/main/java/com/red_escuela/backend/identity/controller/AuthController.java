package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.ActivateAccountRequest;
import com.red_escuela.backend.identity.dto.AuthResponse;
import com.red_escuela.backend.identity.dto.ClientContext;
import com.red_escuela.backend.identity.dto.ForgotPasswordRequest;
import com.red_escuela.backend.identity.dto.GoogleLoginRequest;
import com.red_escuela.backend.identity.dto.GoogleRegisterRequest;
import com.red_escuela.backend.identity.dto.LoginRequest;
import com.red_escuela.backend.identity.dto.MfaChallengeResponse;
import com.red_escuela.backend.identity.exception.MfaChallengeRequiredException;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import com.red_escuela.backend.identity.dto.LogoutRequest;
import com.red_escuela.backend.identity.dto.RefreshRequest;
import com.red_escuela.backend.identity.dto.RegisterRequest;
import com.red_escuela.backend.identity.dto.ResetPasswordRequest;
import com.red_escuela.backend.identity.dto.VerifyResetCodeRequest;
import com.red_escuela.backend.identity.dto.VerifyResetCodeResponse;
import com.red_escuela.backend.identity.exception.RateLimitExceededException;
import com.red_escuela.backend.identity.exception.InvalidRefreshTokenException;
import com.red_escuela.backend.identity.infrastructure.LoginRateLimiter;
import com.red_escuela.backend.identity.infrastructure.RefreshCookieSession;
import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.usecase.auth.ActivateAccountCommand;
import com.red_escuela.backend.identity.usecase.auth.ActivateAccountUseCase;
import com.red_escuela.backend.identity.dto.ActivationTokenStatusRequest;
import com.red_escuela.backend.identity.dto.ActivationTokenStatusResponse;
import com.red_escuela.backend.identity.usecase.auth.CheckActivationTokenStatusUseCase;
import com.red_escuela.backend.identity.usecase.auth.LoginCommand;
import com.red_escuela.backend.identity.usecase.auth.LoginUseCase;
import com.red_escuela.backend.identity.usecase.auth.LoginWithGoogleUseCase;
import com.red_escuela.backend.identity.usecase.auth.LogoutUseCase;
import com.red_escuela.backend.identity.usecase.auth.RefreshTokenUseCase;
import com.red_escuela.backend.identity.usecase.auth.RegisterUseCase;
import com.red_escuela.backend.identity.usecase.auth.RegisterWithGoogleCommand;
import com.red_escuela.backend.identity.usecase.auth.RegisterWithGoogleUseCase;
import com.red_escuela.backend.identity.usecase.auth.RequestPasswordResetUseCase;
import com.red_escuela.backend.identity.usecase.auth.ResetPasswordCommand;
import com.red_escuela.backend.identity.usecase.auth.ResetPasswordUseCase;
import com.red_escuela.backend.identity.usecase.auth.VerifyResetCodeCommand;
import com.red_escuela.backend.identity.usecase.auth.VerifyResetCodeUseCase;
import com.red_escuela.backend.shared.exception.ErrorCodeResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final RegisterUseCase registerUseCase;
    private final LoginUseCase loginUseCase;
    private final LoginWithGoogleUseCase loginWithGoogleUseCase;
    private final RegisterWithGoogleUseCase registerWithGoogleUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final LogoutUseCase logoutUseCase;
    private final RequestPasswordResetUseCase requestPasswordResetUseCase;
    private final VerifyResetCodeUseCase verifyResetCodeUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;
    private final ActivateAccountUseCase activateAccountUseCase;
    private final CheckActivationTokenStatusUseCase checkActivationTokenStatusUseCase;
    private final LoginRateLimiter rateLimiter;
    private final RefreshCookieSession refreshCookieSession;
    private final AuthResponseFactory authResponseFactory;

    public AuthController(RegisterUseCase registerUseCase, LoginUseCase loginUseCase,
                           LoginWithGoogleUseCase loginWithGoogleUseCase, RegisterWithGoogleUseCase registerWithGoogleUseCase,
                           RefreshTokenUseCase refreshTokenUseCase, LogoutUseCase logoutUseCase,
                           RequestPasswordResetUseCase requestPasswordResetUseCase, VerifyResetCodeUseCase verifyResetCodeUseCase,
                           ResetPasswordUseCase resetPasswordUseCase, ActivateAccountUseCase activateAccountUseCase,
                           CheckActivationTokenStatusUseCase checkActivationTokenStatusUseCase,
                           LoginRateLimiter rateLimiter,
                           RefreshCookieSession refreshCookieSession, AuthResponseFactory authResponseFactory) {
        this.registerUseCase = registerUseCase;
        this.loginUseCase = loginUseCase;
        this.loginWithGoogleUseCase = loginWithGoogleUseCase;
        this.registerWithGoogleUseCase = registerWithGoogleUseCase;
        this.refreshTokenUseCase = refreshTokenUseCase;
        this.logoutUseCase = logoutUseCase;
        this.requestPasswordResetUseCase = requestPasswordResetUseCase;
        this.verifyResetCodeUseCase = verifyResetCodeUseCase;
        this.resetPasswordUseCase = resetPasswordUseCase;
        this.activateAccountUseCase = activateAccountUseCase;
        this.checkActivationTokenStatusUseCase = checkActivationTokenStatusUseCase;
        this.rateLimiter = rateLimiter;
        this.refreshCookieSession = refreshCookieSession;
        this.authResponseFactory = authResponseFactory;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiter.tryConsumeRegister(httpRequest.getRemoteAddr())) {
            throw new RateLimitExceededException("Demasiados registros desde esta IP, esperá un momento antes de reintentar");
        }
        if (!rateLimiter.tryConsumeRegisterForUser(httpRequest.getRemoteAddr(), request.username())) {
            throw new RateLimitExceededException("Demasiados intentos de registro, esperá un momento antes de reintentar");
        }
        AuthTokens tokens = registerUseCase.register(request);
        return withRefreshCookie(HttpStatus.CREATED, tokens);
    }

    @PostMapping("/login")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "202", content = @Content(schema = @Schema(implementation = MfaChallengeResponse.class)))
    })
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        if (!rateLimiter.tryConsumeLogin(ip)) {
            throw new RateLimitExceededException("Demasiados intentos de login, esperá un momento antes de reintentar");
        }
        try {
            AuthTokens tokens = loginUseCase.login(new LoginCommand(request.username(), request.password(), ip));
            return withRefreshCookie(HttpStatus.OK, tokens);
        } catch (MfaChallengeRequiredException required) {
            return mfaChallenge(required);
        }
    }

    @PostMapping("/google")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "202", content = @Content(schema = @Schema(implementation = MfaChallengeResponse.class)))
    })
    public ResponseEntity<?> loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiter.tryConsumeLogin(httpRequest.getRemoteAddr())) {
            throw new RateLimitExceededException("Demasiados intentos de login, esperá un momento antes de reintentar");
        }
        try {
            AuthTokens tokens = loginWithGoogleUseCase.login(request.idToken());
            return withRefreshCookie(HttpStatus.OK, tokens);
        } catch (MfaChallengeRequiredException required) {
            return mfaChallenge(required);
        }
    }

    @PostMapping("/google/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<AuthResponse> registerWithGoogle(@Valid @RequestBody GoogleRegisterRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiter.tryConsumeRegister(httpRequest.getRemoteAddr())) {
            throw new RateLimitExceededException("Demasiados registros desde esta IP, esperá un momento antes de reintentar");
        }
        AuthTokens tokens = registerWithGoogleUseCase.register(new RegisterWithGoogleCommand(request.idToken(), request.institutionId()));
        return withRefreshCookie(HttpStatus.CREATED, tokens);
    }

    @PostMapping("/refresh")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "423", content = @Content(schema = @Schema(implementation = ErrorCodeResponse.class)))
    })
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody(required = false) RefreshRequest request, HttpServletRequest httpRequest) {
        String rawToken = refreshCookieSession.resolveToken(httpRequest, request == null ? null : request.refreshToken())
                .orElseThrow(InvalidRefreshTokenException::new);
        ClientContext clientContext = ClientContext.of(httpRequest.getHeader("User-Agent"), httpRequest.getRemoteAddr());
        AuthTokens tokens = refreshTokenUseCase.refresh(rawToken, clientContext,
                request == null ? null : request.activeRole());
        return withRefreshCookie(HttpStatus.OK, tokens);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> logout(@Valid @RequestBody(required = false) LogoutRequest request, HttpServletRequest httpRequest) {
        refreshCookieSession.resolveToken(httpRequest, request == null ? null : request.refreshToken())
                .ifPresent(logoutUseCase::logout);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookieSession.expiredCookie())
                .build();
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiter.tryConsumeForgotPassword(httpRequest.getRemoteAddr())) {
            throw new RateLimitExceededException("Demasiadas solicitudes de recuperación, esperá un momento antes de reintentar");
        }
        requestPasswordResetUseCase.requestReset(request.email());
    }

    @PostMapping("/verify-reset-code")
    public VerifyResetCodeResponse verifyResetCode(@Valid @RequestBody VerifyResetCodeRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiter.tryConsumeForgotPassword(httpRequest.getRemoteAddr())) {
            throw new RateLimitExceededException("Demasiados intentos, esperá un momento antes de reintentar");
        }
        String resetToken = verifyResetCodeUseCase.verify(new VerifyResetCodeCommand(request.email(), request.code(), httpRequest.getRemoteAddr()));
        return VerifyResetCodeResponse.from(resetToken);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        resetPasswordUseCase.reset(new ResetPasswordCommand(request.resetToken(), request.newPassword()));
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activateAccount(@Valid @RequestBody ActivateAccountRequest request) {
        activateAccountUseCase.activate(new ActivateAccountCommand(request.token(), request.newPassword()));
    }

    @PostMapping("/activation-token/status")
    public ActivationTokenStatusResponse checkActivationTokenStatus(@Valid @RequestBody(required = false) ActivationTokenStatusRequest request) {
        return checkActivationTokenStatusUseCase.checkActivationTokenStatus(request == null ? null : request.token());
    }

    private ResponseEntity<MfaChallengeResponse> mfaChallenge(MfaChallengeRequiredException required) {
        return authResponseFactory.mfaChallenge(required);
    }

    private ResponseEntity<AuthResponse> withRefreshCookie(HttpStatus status, AuthTokens tokens) {
        return authResponseFactory.withRefreshCookie(status, tokens);
    }
}
