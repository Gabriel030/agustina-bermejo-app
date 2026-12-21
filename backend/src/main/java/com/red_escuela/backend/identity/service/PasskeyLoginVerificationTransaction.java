package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.PasskeyLoginCommand;
import com.red_escuela.backend.identity.entity.LoginAttempt;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import com.red_escuela.backend.identity.exception.InvalidPasskeyException;
import com.red_escuela.backend.identity.exception.MfaChallengeRequiredException;
import com.red_escuela.backend.identity.exception.PasskeyPasswordRequiredException;
import com.red_escuela.backend.identity.repository.LoginAttemptRepository;
import com.red_escuela.backend.identity.repository.PersonPasskeyHandleRepository;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.AuthTokenIssuer;
import com.red_escuela.backend.identity.specialist.ConsumedPasskeyChallenge;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.MfaChallengeIssuer;
import com.red_escuela.backend.identity.specialist.PasskeyChallengeStore;
import com.red_escuela.backend.identity.specialist.PasskeyMfaPolicy;
import com.red_escuela.backend.identity.specialist.PasskeyPasswordWindowPolicy;
import com.red_escuela.backend.identity.specialist.PasskeyRelyingParty;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.AssertionResult;
import com.yubico.webauthn.FinishAssertionOptions;
import com.yubico.webauthn.data.AuthenticatorAssertionResponse;
import com.yubico.webauthn.data.ClientAssertionExtensionOutputs;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.exception.AssertionFailedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Service
public class PasskeyLoginVerificationTransaction {
    static final String ATTEMPTED_USERNAME = "passkey";

    private final PasskeyRelyingParty passkeyRelyingParty;
    private final PasskeySettings passkeySettings;
    private final PasskeyChallengeStore passkeyChallengeStore;
    private final PersonRepository personRepository;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final PersonPasskeyHandleRepository personPasskeyHandleRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final PasskeyPasswordWindowPolicy passkeyPasswordWindowPolicy;
    private final PasskeyMfaPolicy passkeyMfaPolicy;
    private final MfaChallengeIssuer mfaChallengeIssuer;
    private final AuthTokenIssuer authTokenIssuer;
    private final IdentityAuditRecorder identityAuditRecorder;
    private final ObjectMapper objectMapper;

    public PasskeyLoginVerificationTransaction(PasskeyRelyingParty passkeyRelyingParty, PasskeySettings passkeySettings,
                                               PasskeyChallengeStore passkeyChallengeStore, PersonRepository personRepository,
                                               PersonPasskeyRepository personPasskeyRepository,
                                               PersonPasskeyHandleRepository personPasskeyHandleRepository,
                                               LoginAttemptRepository loginAttemptRepository,
                                               PasskeyPasswordWindowPolicy passkeyPasswordWindowPolicy,
                                               PasskeyMfaPolicy passkeyMfaPolicy, MfaChallengeIssuer mfaChallengeIssuer,
                                               AuthTokenIssuer authTokenIssuer, IdentityAuditRecorder identityAuditRecorder,
                                               ObjectMapper objectMapper) {
        this.passkeyRelyingParty = passkeyRelyingParty;
        this.passkeySettings = passkeySettings;
        this.passkeyChallengeStore = passkeyChallengeStore;
        this.personRepository = personRepository;
        this.personPasskeyRepository = personPasskeyRepository;
        this.personPasskeyHandleRepository = personPasskeyHandleRepository;
        this.loginAttemptRepository = loginAttemptRepository;
        this.passkeyPasswordWindowPolicy = passkeyPasswordWindowPolicy;
        this.passkeyMfaPolicy = passkeyMfaPolicy;
        this.mfaChallengeIssuer = mfaChallengeIssuer;
        this.authTokenIssuer = authTokenIssuer;
        this.identityAuditRecorder = identityAuditRecorder;
        this.objectMapper = objectMapper;
    }

    @Transactional(noRollbackFor = {InvalidPasskeyException.class, PasskeyPasswordRequiredException.class,
            MfaChallengeRequiredException.class})
    public AuthTokens verify(PasskeyLoginCommand command) {
        passkeyRelyingParty.get();
        ConsumedPasskeyChallenge challenge = passkeyChallengeStore.consume(command.challengeId(), PasskeyChallengePurpose.LOGIN)
                .orElseThrow(() -> rejected(null, command));
        AssertionResult result = finish(challenge, command);
        PersonPasskey passkey = personPasskeyRepository
                .findByCredentialIdAndRpIdAndRevokedAtIsNull(result.getCredential().getCredentialId().getBytes(), passkeySettings.rpId())
                .orElseThrow(() -> rejected(null, command));
        Person person = personRepository.findById(passkey.getPersonId()).orElseThrow(() -> rejected(null, command));
        PersonPasskeyHandle handle = personPasskeyHandleRepository.findById(person.getId())
                .orElseThrow(() -> rejected(person, command));
        if (passkey.isSuspect() || !result.isSuccess()) {
            throw rejected(person, command);
        }
        if (!result.isSignatureCounterValid()) {
            passkey.setSuspect(true);
            personPasskeyRepository.save(passkey);
            identityAuditRecorder.recordPasskeySuspectCounter(passkey);
            throw rejected(person, command);
        }
        passkey.setSignCount(result.getSignatureCount());
        if (!canSignIn(person)) {
            personPasskeyRepository.save(passkey);
            throw rejected(person, command);
        }
        if (passkeyPasswordWindowPolicy.isPasswordRequired(person, handle)) {
            personPasskeyRepository.save(passkey);
            recordAttempt(person, false, command.ipAddress());
            throw new PasskeyPasswordRequiredException();
        }
        passkey.setLastUsedAt(ApplicationTime.now());
        personPasskeyRepository.save(passkey);
        recordAttempt(person, true, command.ipAddress());
        if (passkeyMfaPolicy.requiresCodeAfterPasskey(person, handle)) {
            mfaChallengeIssuer.requireNoChallenge(person);
        }
        return authTokenIssuer.issueTokens(person);
    }

    private AssertionResult finish(ConsumedPasskeyChallenge challenge, PasskeyLoginCommand command) {
        try {
            PublicKeyCredential<AuthenticatorAssertionResponse, ClientAssertionExtensionOutputs> credential =
                    PublicKeyCredential.parseAssertionResponseJson(objectMapper.writeValueAsString(command.credential()));
            return passkeyRelyingParty.get().finishAssertion(FinishAssertionOptions.builder()
                    .request(AssertionRequest.fromJson(challenge.optionsJson()))
                    .response(credential)
                    .build());
        } catch (AssertionFailedException | IOException | JacksonException | IllegalArgumentException e) {
            throw rejected(null, command);
        }
    }

    private boolean canSignIn(Person person) {
        boolean locked = person.getLockedUntil() != null && person.getLockedUntil().isAfter(ApplicationTime.now());
        return person.getStatus() == StatusType.ACTIVE && !locked && !person.isMustChangePassword();
    }

    private InvalidPasskeyException rejected(Person person, PasskeyLoginCommand command) {
        recordAttempt(person, false, command.ipAddress());
        return new InvalidPasskeyException();
    }

    private void recordAttempt(Person person, boolean successful, String ipAddress) {
        LoginAttempt attempt = new LoginAttempt();
        attempt.setAttemptedUsername(ATTEMPTED_USERNAME);
        attempt.setPerson(person);
        attempt.setSuccessful(successful);
        attempt.setIpAddress(ipAddress);
        attempt.setAttemptedAt(ApplicationTime.now());
        loginAttemptRepository.save(attempt);
    }
}
