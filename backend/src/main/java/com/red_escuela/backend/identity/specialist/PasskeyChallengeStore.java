package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.PasskeyChallenge;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import com.red_escuela.backend.identity.repository.PasskeyChallengeRepository;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PasskeyChallengeStore {
    private final PasskeyChallengeRepository passkeyChallengeRepository;
    private final SecureTokenGenerator secureTokenGenerator;
    private final PasskeySettings passkeySettings;

    public PasskeyChallengeStore(PasskeyChallengeRepository passkeyChallengeRepository, SecureTokenGenerator secureTokenGenerator,
                                 PasskeySettings passkeySettings) {
        this.passkeyChallengeRepository = passkeyChallengeRepository;
        this.secureTokenGenerator = secureTokenGenerator;
        this.passkeySettings = passkeySettings;
    }

    @Transactional
    public IssuedPasskeyChallenge issue(PasskeyChallengePurpose purpose, Long personId, String optionsJson, String ipAddress) {
        LocalDateTime now = ApplicationTime.now();
        String challengeId = secureTokenGenerator.generate();
        passkeyChallengeRepository.save(PasskeyChallenge.builder()
                .tokenHash(TokenHashUtil.sha256Hex(challengeId))
                .purpose(purpose)
                .personId(personId)
                .optionsJson(optionsJson)
                .ipAddress(ipAddress)
                .expiresAt(now.plusSeconds(passkeySettings.challengeSeconds()))
                .createdAt(now)
                .build());
        return new IssuedPasskeyChallenge(challengeId, passkeySettings.challengeSeconds());
    }

    @Transactional
    public Optional<ConsumedPasskeyChallenge> consume(String challengeId, PasskeyChallengePurpose purpose) {
        if (challengeId == null || challengeId.isBlank()) {
            return Optional.empty();
        }
        String tokenHash = TokenHashUtil.sha256Hex(challengeId);
        int consumed = passkeyChallengeRepository.markAsConsumed(tokenHash, purpose, ApplicationTime.now());
        if (consumed != 1) {
            return Optional.empty();
        }
        return passkeyChallengeRepository.findByTokenHash(tokenHash)
                .map(challenge -> new ConsumedPasskeyChallenge(challenge.getPersonId(), challenge.getOptionsJson()));
    }
}
