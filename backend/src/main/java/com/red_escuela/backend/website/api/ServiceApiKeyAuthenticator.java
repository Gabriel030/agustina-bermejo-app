package com.red_escuela.backend.website.api;

import com.red_escuela.backend.website.domain.ServiceApiKeyToken;
import com.red_escuela.backend.website.entity.ServiceApiKey;
import com.red_escuela.backend.website.repository.ServiceApiKeyRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Component
public class ServiceApiKeyAuthenticator {

    private static final Duration LAST_USE_PRECISION = Duration.ofMinutes(1);

    private final ServiceApiKeyRepository serviceApiKeyRepository;
    private final Clock clock;

    public ServiceApiKeyAuthenticator(ServiceApiKeyRepository serviceApiKeyRepository, Clock clock) {
        this.serviceApiKeyRepository = serviceApiKeyRepository;
        this.clock = clock;
    }

    @Transactional
    public Optional<AuthenticatedServiceKey> authenticate(String presentedKey) {
        LocalDateTime now = LocalDateTime.now(clock);
        return ServiceApiKeyToken.parse(presentedKey)
                .flatMap(token -> serviceApiKeyRepository.findByKeyId(token.keyId())
                        .filter(key -> token.matches(key.getSecretHash()) && key.isActiveAt(now)))
                .map(key -> {
                    recordUse(key, now);
                    return new AuthenticatedServiceKey(key.getKeyId(), key.getScope().authority());
                });
    }

    private void recordUse(ServiceApiKey key, LocalDateTime now) {
        int updated = serviceApiKeyRepository.markUsed(key.getId(), now, now.minus(LAST_USE_PRECISION));
        if (updated > 0 && key.expiresSoonAt(now)) {
            log.warn("La clave de servicio {} vence el {}", key.getKeyId(), key.getExpiresAt());
        }
    }
}
