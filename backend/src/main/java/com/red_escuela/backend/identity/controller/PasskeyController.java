package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.dto.AuthResponse;
import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.MfaChallengeResponse;
import com.red_escuela.backend.identity.dto.PasskeyAvailabilityResponse;
import com.red_escuela.backend.identity.dto.PasskeyLoginCommand;
import com.red_escuela.backend.identity.dto.PasskeyLoginOptionsResponse;
import com.red_escuela.backend.identity.dto.PasskeyLoginVerifyRequest;
import com.red_escuela.backend.identity.exception.MfaChallengeRequiredException;
import com.red_escuela.backend.identity.infrastructure.AuthResponseFactory;
import com.red_escuela.backend.identity.usecase.auth.FinishPasskeyLoginUseCase;
import com.red_escuela.backend.identity.usecase.auth.StartPasskeyLoginUseCase;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.ResponseEntity;
import com.red_escuela.backend.identity.dto.PasskeyItemResponse;
import com.red_escuela.backend.identity.dto.PasskeyListResponse;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationCommand;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsCommand;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsRequest;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsResponse;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationVerifyRequest;
import com.red_escuela.backend.identity.dto.PasskeyRenameRequest;
import com.red_escuela.backend.identity.dto.PasskeySettingsCommand;
import com.red_escuela.backend.identity.dto.PasskeySettingsRequest;
import com.red_escuela.backend.identity.dto.PasskeySettingsResponse;
import com.red_escuela.backend.identity.exception.RateLimitExceededException;
import com.red_escuela.backend.identity.infrastructure.PasskeyRateLimiter;
import com.red_escuela.backend.identity.usecase.auth.CheckPasskeyAvailabilityUseCase;
import com.red_escuela.backend.identity.usecase.passkey.FinishPasskeyRegistrationUseCase;
import com.red_escuela.backend.identity.usecase.passkey.ListOwnPasskeysUseCase;
import com.red_escuela.backend.identity.usecase.passkey.RemovePasskeyUseCase;
import com.red_escuela.backend.identity.usecase.passkey.RenamePasskeyUseCase;
import com.red_escuela.backend.identity.usecase.passkey.StartPasskeyRegistrationUseCase;
import com.red_escuela.backend.identity.usecase.passkey.UpdatePasskeySettingsUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PasskeyController {
    private final CheckPasskeyAvailabilityUseCase checkPasskeyAvailabilityUseCase;
    private final ListOwnPasskeysUseCase listOwnPasskeysUseCase;
    private final StartPasskeyRegistrationUseCase startPasskeyRegistrationUseCase;
    private final FinishPasskeyRegistrationUseCase finishPasskeyRegistrationUseCase;
    private final RenamePasskeyUseCase renamePasskeyUseCase;
    private final RemovePasskeyUseCase removePasskeyUseCase;
    private final UpdatePasskeySettingsUseCase updatePasskeySettingsUseCase;
    private final PasskeyRateLimiter passkeyRateLimiter;
    private final CurrentActorFinder currentActorFinder;
    private final StartPasskeyLoginUseCase startPasskeyLoginUseCase;
    private final FinishPasskeyLoginUseCase finishPasskeyLoginUseCase;
    private final AuthResponseFactory authResponseFactory;

    public PasskeyController(CheckPasskeyAvailabilityUseCase checkPasskeyAvailabilityUseCase,
                             ListOwnPasskeysUseCase listOwnPasskeysUseCase,
                             StartPasskeyRegistrationUseCase startPasskeyRegistrationUseCase,
                             FinishPasskeyRegistrationUseCase finishPasskeyRegistrationUseCase,
                             RenamePasskeyUseCase renamePasskeyUseCase, RemovePasskeyUseCase removePasskeyUseCase,
                             UpdatePasskeySettingsUseCase updatePasskeySettingsUseCase, PasskeyRateLimiter passkeyRateLimiter,
                             CurrentActorFinder currentActorFinder, StartPasskeyLoginUseCase startPasskeyLoginUseCase,
                             FinishPasskeyLoginUseCase finishPasskeyLoginUseCase, AuthResponseFactory authResponseFactory) {
        this.checkPasskeyAvailabilityUseCase = checkPasskeyAvailabilityUseCase;
        this.listOwnPasskeysUseCase = listOwnPasskeysUseCase;
        this.startPasskeyRegistrationUseCase = startPasskeyRegistrationUseCase;
        this.finishPasskeyRegistrationUseCase = finishPasskeyRegistrationUseCase;
        this.renamePasskeyUseCase = renamePasskeyUseCase;
        this.removePasskeyUseCase = removePasskeyUseCase;
        this.updatePasskeySettingsUseCase = updatePasskeySettingsUseCase;
        this.passkeyRateLimiter = passkeyRateLimiter;
        this.currentActorFinder = currentActorFinder;
        this.startPasskeyLoginUseCase = startPasskeyLoginUseCase;
        this.finishPasskeyLoginUseCase = finishPasskeyLoginUseCase;
        this.authResponseFactory = authResponseFactory;
    }

    @GetMapping("/auth/passkey/availability")
    public PasskeyAvailabilityResponse availability() {
        return checkPasskeyAvailabilityUseCase.checkAvailability();
    }

    @PostMapping("/auth/passkey/login/options")
    public PasskeyLoginOptionsResponse startLogin(HttpServletRequest httpRequest) {
        consumeLoginBudget(httpRequest);
        return startPasskeyLoginUseCase.startLogin(httpRequest.getRemoteAddr());
    }

    @PostMapping("/auth/passkey/login/verify")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "202", content = @Content(schema = @Schema(implementation = MfaChallengeResponse.class)))
    })
    public ResponseEntity<?> finishLogin(@Valid @RequestBody PasskeyLoginVerifyRequest request, HttpServletRequest httpRequest) {
        consumeLoginBudget(httpRequest);
        try {
            AuthTokens tokens = finishPasskeyLoginUseCase.finishLogin(
                    new PasskeyLoginCommand(request.challengeId(), request.credential(), httpRequest.getRemoteAddr()));
            return authResponseFactory.withRefreshCookie(HttpStatus.OK, tokens);
        } catch (MfaChallengeRequiredException required) {
            return authResponseFactory.mfaChallenge(required);
        }
    }

    @GetMapping("/me/passkeys")
    public PasskeyListResponse list() {
        return listOwnPasskeysUseCase.listPasskeys(currentActorFinder.currentPersonId());
    }

    @PostMapping("/me/passkeys/registration/options")
    public PasskeyRegistrationOptionsResponse startRegistration(@Valid @RequestBody PasskeyRegistrationOptionsRequest request,
                                                                HttpServletRequest httpRequest) {
        Long personId = currentActorFinder.currentPersonId();
        consumeRegistrationBudget(httpRequest, personId);
        return startPasskeyRegistrationUseCase.startRegistration(
                new PasskeyRegistrationOptionsCommand(personId, request.currentPassword(), httpRequest.getRemoteAddr()));
    }

    @PostMapping("/me/passkeys/registration/verify")
    @ResponseStatus(HttpStatus.CREATED)
    public PasskeyItemResponse finishRegistration(@Valid @RequestBody PasskeyRegistrationVerifyRequest request,
                                                  HttpServletRequest httpRequest) {
        Long personId = currentActorFinder.currentPersonId();
        consumeRegistrationBudget(httpRequest, personId);
        return finishPasskeyRegistrationUseCase.finishRegistration(new PasskeyRegistrationCommand(personId, request.challengeId(),
                request.credential(), request.deviceName(), httpRequest.getHeader(HttpHeaders.USER_AGENT)));
    }

    @PatchMapping("/me/passkeys/{id}")
    public PasskeyItemResponse rename(@PathVariable Long id, @Valid @RequestBody PasskeyRenameRequest request) {
        return renamePasskeyUseCase.renamePasskey(currentActorFinder.currentPersonId(), id, request.deviceName());
    }

    @DeleteMapping("/me/passkeys/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        removePasskeyUseCase.removePasskey(currentActorFinder.currentPersonId(), id);
    }

    @PutMapping("/me/passkeys/settings")
    public PasskeySettingsResponse updateSettings(@Valid @RequestBody PasskeySettingsRequest request) {
        return updatePasskeySettingsUseCase.updateSettings(
                new PasskeySettingsCommand(currentActorFinder.currentPersonId(), request.requireMfaCode(), request.currentPassword()));
    }

    private void consumeLoginBudget(HttpServletRequest httpRequest) {
        if (!passkeyRateLimiter.tryConsume("login-ip:" + httpRequest.getRemoteAddr())) {
            throw new RateLimitExceededException("Demasiados intentos de login, esperá un momento antes de reintentar");
        }
    }

    private void consumeRegistrationBudget(HttpServletRequest httpRequest, Long personId) {
        if (!passkeyRateLimiter.tryConsume("ip:" + httpRequest.getRemoteAddr())
                || !passkeyRateLimiter.tryConsume("person:" + personId)) {
            throw new RateLimitExceededException("Demasiados intentos, esperá un momento antes de reintentar");
        }
    }
}
