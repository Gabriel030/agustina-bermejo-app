package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.SessionUnlockCommand;
import com.red_escuela.backend.identity.entity.LoginAttempt;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.exception.InvalidCredentialsException;
import com.red_escuela.backend.identity.exception.InvalidPasskeyException;
import com.red_escuela.backend.identity.exception.InvalidRefreshTokenException;
import com.red_escuela.backend.identity.infrastructure.GoogleIdTokenService;
import com.red_escuela.backend.identity.repository.LoginAttemptRepository;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import com.red_escuela.backend.identity.repository.RefreshTokenState;
import com.red_escuela.backend.identity.specialist.AuthTokenIssuer;
import com.red_escuela.backend.identity.specialist.ConsumedPasskeyChallenge;
import com.red_escuela.backend.identity.specialist.IdentityAuditRecorder;
import com.red_escuela.backend.identity.specialist.PasskeyAssertionFinisher;
import com.red_escuela.backend.identity.specialist.PasskeyChallengeStore;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.yubico.webauthn.AssertionResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionUnlockTransaction {
    static final String ATTEMPTED_USERNAME = "unlock";

    private final RefreshTokenRepository refreshTokenRepository;
    private final PersonRepository personRepository;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final PasswordEncoder passwordEncoder;
    private final GoogleIdTokenService googleIdTokenService;
    private final PasskeySettings passkeySettings;
    private final PasskeyChallengeStore passkeyChallengeStore;
    private final PasskeyAssertionFinisher passkeyAssertionFinisher;
    private final AuthTokenIssuer authTokenIssuer;
    private final IdentityAuditRecorder identityAuditRecorder;
    private final int lockoutMaxAttempts;
    private final long lockoutDurationMinutes;

    public SessionUnlockTransaction(RefreshTokenRepository refreshTokenRepository, PersonRepository personRepository,
                                    PersonPasskeyRepository personPasskeyRepository,
                                    LoginAttemptRepository loginAttemptRepository, PasswordEncoder passwordEncoder,
                                    GoogleIdTokenService googleIdTokenService, PasskeySettings passkeySettings,
                                    PasskeyChallengeStore passkeyChallengeStore,
                                    PasskeyAssertionFinisher passkeyAssertionFinisher, AuthTokenIssuer authTokenIssuer,
                                    IdentityAuditRecorder identityAuditRecorder,
                                    @Value("${auth.lockout.max-attempts}") int lockoutMaxAttempts,
                                    @Value("${auth.lockout.duration-minutes}") long lockoutDurationMinutes) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.personRepository = personRepository;
        this.personPasskeyRepository = personPasskeyRepository;
        this.loginAttemptRepository = loginAttemptRepository;
        this.passwordEncoder = passwordEncoder;
        this.googleIdTokenService = googleIdTokenService;
        this.passkeySettings = passkeySettings;
        this.passkeyChallengeStore = passkeyChallengeStore;
        this.passkeyAssertionFinisher = passkeyAssertionFinisher;
        this.authTokenIssuer = authTokenIssuer;
        this.identityAuditRecorder = identityAuditRecorder;
        this.lockoutMaxAttempts = lockoutMaxAttempts;
        this.lockoutDurationMinutes = lockoutDurationMinutes;
    }

    @Transactional(noRollbackFor = {InvalidCredentialsException.class, InvalidPasskeyException.class})
    public AuthTokens unlock(SessionUnlockCommand command) {
        String hash = TokenHashUtil.sha256Hex(command.refreshToken());
        RefreshTokenState token = refreshTokenRepository.findStateByTokenHash(hash)
                .filter(this::isAlive)
                .orElseThrow(InvalidRefreshTokenException::new);
        Person person = personRepository.findById(token.getPerson().getId()).orElseThrow(InvalidRefreshTokenException::new);
        if (command.credential() != null) {
            verifyPasskey(person, command);
        } else if (command.idToken() != null) {
            verifyGoogle(person, command);
        } else {
            verifyPassword(person, command);
        }
        if (refreshTokenRepository.rotateIfActive(hash, ApplicationTime.now(), null) == 0) {
            throw new InvalidRefreshTokenException();
        }
        identityAuditRecorder.recordSessionUnlocked(person);
        return authTokenIssuer.issueTokens(person, token.getId());
    }

    private boolean isAlive(RefreshTokenState token) {
        return !token.getRevoked()
                && token.getExpiresAt().isAfter(ApplicationTime.now())
                && token.getPerson().getStatus() == StatusType.ACTIVE;
    }

    private void verifyPasskey(Person person, SessionUnlockCommand command) {
        if (isLockedOut(person)) {
            recordAttempt(person, false, command.ipAddress());
            throw new InvalidCredentialsException();
        }
        ConsumedPasskeyChallenge challenge = passkeyChallengeStore.consume(command.challengeId(), PasskeyChallengePurpose.LOGIN)
                .orElseThrow(() -> passkeyRejected(person, command));
        AssertionResult result = passkeyAssertionFinisher.finish(challenge, command.credential())
                .orElseThrow(() -> passkeyRejected(person, command));
        PersonPasskey passkey = personPasskeyRepository
                .findByCredentialIdAndRpIdAndRevokedAtIsNull(result.getCredential().getCredentialId().getBytes(), passkeySettings.rpId())
                .filter(found -> found.getPersonId().equals(person.getId()))
                .orElseThrow(() -> passkeyRejected(person, command));
        if (passkey.isSuspect() || !result.isSuccess()) {
            throw passkeyRejected(person, command);
        }
        if (!result.isSignatureCounterValid()) {
            passkey.setSuspect(true);
            personPasskeyRepository.save(passkey);
            identityAuditRecorder.recordPasskeySuspectCounter(passkey);
            throw passkeyRejected(person, command);
        }
        passkey.setSignCount(result.getSignatureCount());
        passkey.setLastUsedAt(ApplicationTime.now());
        personPasskeyRepository.save(passkey);
        recordAttempt(person, true, command.ipAddress());
    }

    private void verifyGoogle(Person person, SessionUnlockCommand command) {
        String subject = googleIdTokenService.verify(command.idToken()).subject();
        boolean matches = !isLockedOut(person) && subject.equals(person.getGoogleSubjectId());
        recordAttempt(person, matches, command.ipAddress());
        if (!matches) {
            throw new InvalidCredentialsException();
        }
    }

    private void verifyPassword(Person person, SessionUnlockCommand command) {
        if (isLockedOut(person) || person.getPassword() == null || command.password() == null) {
            recordAttempt(person, false, command.ipAddress());
            throw new InvalidCredentialsException();
        }
        boolean matches = passwordEncoder.matches(command.password(), person.getPassword())
                && !person.hasExpiredTemporaryPassword(ApplicationTime.now());
        recordAttempt(person, matches, command.ipAddress());
        if (!matches) {
            registerFailedAttempt(person);
            throw new InvalidCredentialsException();
        }
        person.setFailedLoginAttempts(0);
        person.setLockedUntil(null);
        personRepository.save(person);
    }

    private boolean isLockedOut(Person person) {
        return person.getLockedUntil() != null && person.getLockedUntil().isAfter(ApplicationTime.now());
    }

    private void registerFailedAttempt(Person person) {
        int attempts = person.getFailedLoginAttempts() + 1;
        if (attempts >= lockoutMaxAttempts) {
            person.setLockedUntil(ApplicationTime.now().plusMinutes(lockoutDurationMinutes));
            person.setFailedLoginAttempts(0);
        } else {
            person.setFailedLoginAttempts(attempts);
        }
        personRepository.save(person);
    }

    private InvalidPasskeyException passkeyRejected(Person person, SessionUnlockCommand command) {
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
