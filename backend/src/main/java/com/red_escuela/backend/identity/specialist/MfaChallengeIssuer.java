package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.MfaChallenge;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonMfa;
import com.red_escuela.backend.identity.exception.MfaChallengeRequiredException;
import com.red_escuela.backend.identity.repository.MfaChallengeRepository;
import com.red_escuela.backend.identity.repository.PersonMfaRepository;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class MfaChallengeIssuer {
    private static final Duration STALE_AFTER = Duration.ofDays(1);

    private final MfaPolicy mfaPolicy;
    private final MfaChallengeRepository mfaChallengeRepository;
    private final PersonMfaRepository personMfaRepository;
    private final SecureTokenGenerator secureTokenGenerator;
    private final long challengeMinutes;

    public MfaChallengeIssuer(MfaPolicy mfaPolicy, MfaChallengeRepository mfaChallengeRepository,
                              PersonMfaRepository personMfaRepository, SecureTokenGenerator secureTokenGenerator,
                              @Value("${app.mfa.challenge-minutes:5}") long challengeMinutes) {
        this.mfaPolicy = mfaPolicy;
        this.mfaChallengeRepository = mfaChallengeRepository;
        this.personMfaRepository = personMfaRepository;
        this.secureTokenGenerator = secureTokenGenerator;
        this.challengeMinutes = challengeMinutes;
    }

    public void requireNoChallenge(Person person) {
        requireNoChallenge(person, false);
    }

    public void requireNoChallenge(Person person, boolean passwordVerified) {
        if (!mfaPolicy.requiresMfa(person)) {
            return;
        }
        LocalDateTime now = ApplicationTime.now();
        mfaChallengeRepository.deleteExpiredBefore(now.minus(STALE_AFTER));
        String raw = secureTokenGenerator.generate();
        MfaChallenge challenge = new MfaChallenge();
        challenge.setTokenHash(TokenHashUtil.sha256Hex(raw));
        challenge.setPersonId(person.getId());
        challenge.setExpiresAt(now.plusMinutes(challengeMinutes));
        challenge.setCreatedAt(now);
        challenge.setPasswordVerified(passwordVerified);
        mfaChallengeRepository.save(challenge);
        boolean enrolled = personMfaRepository.findById(person.getId()).map(PersonMfa::isConfirmed).orElse(false);
        throw new MfaChallengeRequiredException(raw, !enrolled, Duration.ofMinutes(challengeMinutes).toSeconds());
    }
}
