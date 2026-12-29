package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.repository.RefreshTokenState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class SessionRelockPolicy {

    private final PasskeySettings passkeySettings;
    private final PersonPasskeyRepository personPasskeyRepository;
    private final Duration idleLimit;

    public SessionRelockPolicy(PasskeySettings passkeySettings, PersonPasskeyRepository personPasskeyRepository,
                               @Value("${app.auth.relock-idle-minutes:30}") long idleMinutes,
                               @Value("${jwt.access-token-expiration-minutes}") long accessTokenMinutes) {
        if (idleMinutes <= accessTokenMinutes) {
            throw new IllegalStateException("app.auth.relock-idle-minutes debe superar jwt.access-token-expiration-minutes ("
                    + accessTokenMinutes + ") y es " + idleMinutes);
        }
        this.passkeySettings = passkeySettings;
        this.personPasskeyRepository = personPasskeyRepository;
        this.idleLimit = Duration.ofMinutes(idleMinutes);
    }

    public boolean appliesTo(Long personId) {
        return passkeySettings.enabled()
                && personPasskeyRepository.countByPersonIdAndRpIdAndRevokedAtIsNull(personId, passkeySettings.rpId()) > 0;
    }

    public boolean isLocked(RefreshTokenState token, LocalDateTime now) {
        boolean expired = token.getLockedAt() != null || token.getCreatedAt().plus(idleLimit).isBefore(now);
        return expired && appliesTo(token.getPerson().getId());
    }
}
