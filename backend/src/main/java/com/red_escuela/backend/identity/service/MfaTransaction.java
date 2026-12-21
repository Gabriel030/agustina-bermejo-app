package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.MfaEnrollment;
import com.red_escuela.backend.identity.dto.MfaEnrollmentStartResponse;
import com.red_escuela.backend.identity.dto.MfaStatusResponse;
import com.red_escuela.backend.identity.dto.MfaVerification;
import com.red_escuela.backend.identity.entity.MfaChallenge;
import com.red_escuela.backend.identity.entity.MfaRecoveryCode;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonMfa;
import com.red_escuela.backend.identity.exception.InvalidCurrentPasswordException;
import com.red_escuela.backend.identity.exception.InvalidMfaChallengeException;
import com.red_escuela.backend.identity.exception.MfaAlreadyEnabledException;
import com.red_escuela.backend.identity.exception.MfaNotAvailableException;
import com.red_escuela.backend.identity.exception.MfaRequiredByRoleException;
import com.red_escuela.backend.identity.exception.InvalidMfaCodeException;
import com.red_escuela.backend.identity.exception.MfaCodeRejectedException;
import com.red_escuela.backend.identity.exception.MfaTemporarilyLockedException;
import com.red_escuela.backend.identity.repository.MfaChallengeRepository;
import com.red_escuela.backend.identity.repository.MfaRecoveryCodeRepository;
import com.red_escuela.backend.identity.repository.PersonMfaRepository;
import com.red_escuela.backend.identity.repository.PersonPasskeyHandleRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.AuthTokenIssuer;
import com.red_escuela.backend.identity.specialist.CurrentPasswordVerifier;
import com.red_escuela.backend.identity.specialist.MfaCrypto;
import com.red_escuela.backend.identity.specialist.PasskeyPasswordLoginRecorder;
import com.red_escuela.backend.identity.specialist.MfaPolicy;
import com.red_escuela.backend.identity.specialist.RecoveryCodeGenerator;
import com.red_escuela.backend.identity.specialist.TotpCodec;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

@Service
public class MfaTransaction {
    private static final String ISSUER = "Red Escuela";

    private final MfaChallengeRepository mfaChallengeRepository;
    private final PersonMfaRepository personMfaRepository;
    private final MfaRecoveryCodeRepository mfaRecoveryCodeRepository;
    private final PersonRepository personRepository;
    private final PersonPasskeyHandleRepository personPasskeyHandleRepository;
    private final TotpCodec totpCodec;
    private final MfaCrypto mfaCrypto;
    private final MfaPolicy mfaPolicy;
    private final RecoveryCodeGenerator recoveryCodeGenerator;
    private final CurrentPasswordVerifier currentPasswordVerifier;
    private final AuthTokenIssuer authTokenIssuer;
    private final int maxChallengeAttempts;
    private final int maxPersonAttempts;
    private final long lockMinutes;
    private final PasskeyPasswordLoginRecorder passkeyPasswordLoginRecorder;

    public MfaTransaction(MfaChallengeRepository mfaChallengeRepository, PersonMfaRepository personMfaRepository,
                          MfaRecoveryCodeRepository mfaRecoveryCodeRepository, PersonRepository personRepository,
                          PersonPasskeyHandleRepository personPasskeyHandleRepository,
                          TotpCodec totpCodec, MfaCrypto mfaCrypto, MfaPolicy mfaPolicy,
                          RecoveryCodeGenerator recoveryCodeGenerator, CurrentPasswordVerifier currentPasswordVerifier, AuthTokenIssuer authTokenIssuer,
                          PasskeyPasswordLoginRecorder passkeyPasswordLoginRecorder,
                          @Value("${app.mfa.max-challenge-attempts:5}") int maxChallengeAttempts,
                          @Value("${app.mfa.max-person-attempts:10}") int maxPersonAttempts,
                          @Value("${app.mfa.lock-minutes:15}") long lockMinutes) {
        this.mfaChallengeRepository = mfaChallengeRepository;
        this.personMfaRepository = personMfaRepository;
        this.mfaRecoveryCodeRepository = mfaRecoveryCodeRepository;
        this.personRepository = personRepository;
        this.personPasskeyHandleRepository = personPasskeyHandleRepository;
        this.totpCodec = totpCodec;
        this.mfaCrypto = mfaCrypto;
        this.mfaPolicy = mfaPolicy;
        this.recoveryCodeGenerator = recoveryCodeGenerator;
        this.currentPasswordVerifier = currentPasswordVerifier;
        this.authTokenIssuer = authTokenIssuer;
        this.maxChallengeAttempts = maxChallengeAttempts;
        this.maxPersonAttempts = maxPersonAttempts;
        this.lockMinutes = lockMinutes;
        this.passkeyPasswordLoginRecorder = passkeyPasswordLoginRecorder;
    }

    @Transactional(noRollbackFor = {InvalidMfaCodeException.class, InvalidMfaChallengeException.class, MfaTemporarilyLockedException.class})
    public MfaVerification verify(String rawChallenge, String code) {
        MfaChallenge challenge = usableChallenge(rawChallenge);
        Person person = activePerson(challenge);
        PersonMfa mfa = lockedMfa(challenge.getPersonId());
        if (!mfa.isConfirmed()) {
            throw new InvalidMfaChallengeException();
        }
        requireNotLocked(mfa);
        Optional<Boolean> usedRecoveryCode = acceptsTotpOrRecoveryCode(mfa, code);
        if (usedRecoveryCode.isEmpty()) {
            registerFailure(challenge, mfa);
            throw new InvalidMfaCodeException();
        }
        challenge.setConsumedAt(ApplicationTime.now());
        resetFailures(mfa);
        mfaRecoveryCodeRepository.flush();
        Integer remaining = usedRecoveryCode.get() ? (int) mfaRecoveryCodeRepository.countByPersonIdAndUsedAtIsNull(mfa.getPersonId()) : null;
        recordPasswordLoginWhenVerified(challenge);
        return new MfaVerification(authTokenIssuer.issueTokens(person), remaining);
    }

    @Transactional(noRollbackFor = {InvalidMfaChallengeException.class})
    public MfaEnrollmentStartResponse startEnrollment(String rawChallenge) {
        MfaChallenge challenge = usableChallenge(rawChallenge);
        Person person = activePerson(challenge);
        PersonMfa existing = personMfaRepository.lockByPersonId(challenge.getPersonId()).orElse(null);
        if (existing != null && existing.isConfirmed()) {
            throw new InvalidMfaChallengeException();
        }
        return beginEnrollment(person, existing);
    }

    private MfaEnrollmentStartResponse beginEnrollment(Person person, PersonMfa existing) {
        String secret = totpCodec.newSecret();
        PersonMfa mfa = existing != null ? existing : new PersonMfa();
        mfa.setPersonId(person.getId());
        mfa.setSecretCiphertext(mfaCrypto.encrypt(secret));
        mfa.setLastUsedStep(0);
        mfa.setFailedAttempts(0);
        mfa.setLockedUntil(null);
        mfa.setCreatedAt(ApplicationTime.now());
        personMfaRepository.save(mfa);
        String account = person.getEmail() != null ? person.getEmail().value() : person.getUsername();
        return new MfaEnrollmentStartResponse(secret, totpCodec.provisioningUri(ISSUER, account, secret));
    }

    @Transactional(noRollbackFor = {InvalidCurrentPasswordException.class})
    public MfaEnrollmentStartResponse startSelfEnrollment(Long personId, String currentPassword) {
        requireAvailable();
        Person person = ownPerson(personId);
        requireOwnPassword(person, currentPassword);
        PersonMfa existing = personMfaRepository.lockByPersonId(personId).orElse(null);
        if (existing != null && existing.isConfirmed()) {
            throw new MfaAlreadyEnabledException();
        }
        return beginEnrollment(person, existing);
    }

    @Transactional(noRollbackFor = {MfaCodeRejectedException.class, MfaTemporarilyLockedException.class})
    public List<String> confirmSelfEnrollment(Long personId, String code) {
        requireAvailable();
        PersonMfa mfa = personMfaRepository.lockByPersonId(personId).orElseThrow(MfaCodeRejectedException::new);
        if (mfa.isConfirmed()) {
            throw new MfaAlreadyEnabledException();
        }
        requireNotLocked(mfa);
        OptionalLong step = totpCodec.matchingStep(mfaCrypto.decrypt(mfa.getSecretCiphertext()), code == null ? "" : code.trim(), nowMillis(), mfa.getLastUsedStep());
        if (step.isEmpty()) {
            registerFailure(null, mfa);
            throw new MfaCodeRejectedException();
        }
        mfa.setLastUsedStep(step.getAsLong());
        mfa.setConfirmedAt(ApplicationTime.now());
        resetFailures(mfa);
        return replaceRecoveryCodes(personId);
    }

    @Transactional(noRollbackFor = {MfaCodeRejectedException.class, MfaTemporarilyLockedException.class, InvalidCurrentPasswordException.class})
    public void disable(Long personId, String currentPassword, String code) {
        Person person = ownPerson(personId);
        if (mfaPolicy.roleRequires(person)) {
            throw new MfaRequiredByRoleException();
        }
        requireOwnPassword(person, currentPassword);
        PersonMfa mfa = personMfaRepository.lockByPersonId(personId).filter(PersonMfa::isConfirmed).orElseThrow(MfaCodeRejectedException::new);
        requireNotLocked(mfa);
        if (acceptsTotpOrRecoveryCode(mfa, code).isEmpty()) {
            registerFailure(null, mfa);
            throw new MfaCodeRejectedException();
        }
        mfaRecoveryCodeRepository.deleteByPersonId(personId);
        personMfaRepository.delete(mfa);
        personPasskeyHandleRepository.findById(personId).ifPresent(handle -> handle.setRequireMfaCode(false));
    }

    private void requireAvailable() {
        if (!mfaCrypto.isConfigured()) {
            throw new MfaNotAvailableException();
        }
    }

    private Person ownPerson(Long personId) {
        return personRepository.findById(personId).orElseThrow(MfaCodeRejectedException::new);
    }

    private void requireOwnPassword(Person person, String currentPassword) {
        if (person.getPassword() != null) {
            currentPasswordVerifier.requireMatches(person, currentPassword);
        }
    }

    @Transactional(noRollbackFor = {InvalidMfaCodeException.class, InvalidMfaChallengeException.class, MfaTemporarilyLockedException.class})
    public MfaEnrollment confirmEnrollment(String rawChallenge, String code) {
        MfaChallenge challenge = usableChallenge(rawChallenge);
        Person person = activePerson(challenge);
        PersonMfa mfa = lockedMfa(challenge.getPersonId());
        if (mfa.isConfirmed()) {
            throw new InvalidMfaChallengeException();
        }
        requireNotLocked(mfa);
        OptionalLong step = totpCodec.matchingStep(mfaCrypto.decrypt(mfa.getSecretCiphertext()), code == null ? "" : code.trim(), nowMillis(), mfa.getLastUsedStep());
        if (step.isEmpty()) {
            registerFailure(challenge, mfa);
            throw new InvalidMfaCodeException();
        }
        mfa.setLastUsedStep(step.getAsLong());
        mfa.setConfirmedAt(ApplicationTime.now());
        resetFailures(mfa);
        List<String> recoveryCodes = replaceRecoveryCodes(mfa.getPersonId());
        challenge.setConsumedAt(ApplicationTime.now());
        recordPasswordLoginWhenVerified(challenge);
        return new MfaEnrollment(authTokenIssuer.issueTokens(person), recoveryCodes);
    }

    private void recordPasswordLoginWhenVerified(MfaChallenge challenge) {
        if (challenge.isPasswordVerified()) {
            passkeyPasswordLoginRecorder.record(challenge.getPersonId());
        }
    }

    @Transactional(noRollbackFor = {MfaCodeRejectedException.class, MfaTemporarilyLockedException.class})
    public List<String> regenerateRecoveryCodes(Long personId, String code) {
        PersonMfa mfa = personMfaRepository.lockByPersonId(personId).orElseThrow(MfaCodeRejectedException::new);
        if (!mfa.isConfirmed()) {
            throw new MfaCodeRejectedException();
        }
        requireNotLocked(mfa);
        OptionalLong step = totpCodec.matchingStep(mfaCrypto.decrypt(mfa.getSecretCiphertext()), code == null ? "" : code.trim(), nowMillis(), mfa.getLastUsedStep());
        if (step.isEmpty()) {
            registerFailure(null, mfa);
            throw new MfaCodeRejectedException();
        }
        mfa.setLastUsedStep(step.getAsLong());
        resetFailures(mfa);
        return replaceRecoveryCodes(personId);
    }

    private Optional<Boolean> acceptsTotpOrRecoveryCode(PersonMfa mfa, String code) {
        String trimmed = code == null ? "" : code.trim();
        OptionalLong step = totpCodec.matchingStep(mfaCrypto.decrypt(mfa.getSecretCiphertext()), trimmed, nowMillis(), mfa.getLastUsedStep());
        if (step.isPresent()) {
            mfa.setLastUsedStep(step.getAsLong());
            return Optional.of(false);
        }
        String normalized = recoveryCodeGenerator.normalize(trimmed);
        if (!recoveryCodeGenerator.looksLikeRecoveryCode(normalized)) {
            return Optional.empty();
        }
        String hash = mfaCrypto.keyedHash(recoveryCodeGenerator.canonical(normalized));
        return mfaRecoveryCodeRepository.findFirstByPersonIdAndCodeHashAndUsedAtIsNull(mfa.getPersonId(), hash)
                .map(stored -> {
                    stored.setUsedAt(ApplicationTime.now());
                    return true;
                });
    }

    @Transactional(readOnly = true)
    public MfaStatusResponse status(Long personId) {
        Person person = ownPerson(personId);
        boolean enabled = personMfaRepository.findById(personId).map(PersonMfa::isConfirmed).orElse(false);
        int remaining = (int) mfaRecoveryCodeRepository.countByPersonIdAndUsedAtIsNull(personId);
        int total = (int) mfaRecoveryCodeRepository.countByPersonId(personId);
        return new MfaStatusResponse(mfaCrypto.isConfigured(), mfaPolicy.roleRequires(person), enabled, remaining, total);
    }

    private List<String> replaceRecoveryCodes(Long personId) {
        mfaRecoveryCodeRepository.deleteByPersonId(personId);
        mfaRecoveryCodeRepository.flush();
        List<String> codes = recoveryCodeGenerator.generate();
        LocalDateTime now = ApplicationTime.now();
        for (String plain : codes) {
            MfaRecoveryCode stored = new MfaRecoveryCode();
            stored.setPersonId(personId);
            stored.setCodeHash(mfaCrypto.keyedHash(plain));
            stored.setCreatedAt(now);
            mfaRecoveryCodeRepository.save(stored);
        }
        return codes;
    }

    private MfaChallenge usableChallenge(String rawChallenge) {
        if (rawChallenge == null || rawChallenge.isBlank()) {
            throw new InvalidMfaChallengeException();
        }
        return mfaChallengeRepository.findByTokenHash(TokenHashUtil.sha256Hex(rawChallenge))
                .filter(challenge -> challenge.isUsableAt(ApplicationTime.now()))
                .orElseThrow(InvalidMfaChallengeException::new);
    }

    private Person activePerson(MfaChallenge challenge) {
        return personRepository.findById(challenge.getPersonId())
                .filter(person -> person.getStatus() == StatusType.ACTIVE)
                .filter(mfaPolicy::requiresMfa)
                .orElseThrow(InvalidMfaChallengeException::new);
    }

    private PersonMfa lockedMfa(Long personId) {
        return personMfaRepository.lockByPersonId(personId).orElseThrow(InvalidMfaChallengeException::new);
    }

    private void requireNotLocked(PersonMfa mfa) {
        LocalDateTime now = ApplicationTime.now();
        if (mfa.getLockedUntil() != null && mfa.getLockedUntil().isAfter(now)) {
            throw new MfaTemporarilyLockedException(Duration.between(now, mfa.getLockedUntil()));
        }
    }

    private void registerFailure(MfaChallenge challenge, PersonMfa mfa) {
        LocalDateTime now = ApplicationTime.now();
        if (challenge != null) {
            challenge.setFailedAttempts(challenge.getFailedAttempts() + 1);
            if (challenge.getFailedAttempts() >= maxChallengeAttempts) {
                challenge.setConsumedAt(now);
            }
        }
        int attempts = mfa.getFailedAttempts() + 1;
        if (attempts >= maxPersonAttempts) {
            mfa.setLockedUntil(now.plusMinutes(lockMinutes));
            mfa.setFailedAttempts(0);
        } else {
            mfa.setFailedAttempts(attempts);
        }
    }

    private void resetFailures(PersonMfa mfa) {
        mfa.setFailedAttempts(0);
        mfa.setLockedUntil(null);
    }

    private long nowMillis() {
        return ApplicationTime.instant().toEpochMilli();
    }
}
