package com.red_escuela.backend.website.service;

import com.red_escuela.backend.website.domain.ServiceApiKeySummary;
import com.red_escuela.backend.website.entity.ServiceApiKey;
import com.red_escuela.backend.website.repository.ServiceApiKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ServiceApiKeyLister {

    private final ServiceApiKeyRepository serviceApiKeyRepository;
    private final Clock clock;

    public ServiceApiKeyLister(ServiceApiKeyRepository serviceApiKeyRepository, Clock clock) {
        this.serviceApiKeyRepository = serviceApiKeyRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ServiceApiKeySummary> listServiceApiKeys() {
        LocalDateTime now = LocalDateTime.now(clock);
        return serviceApiKeyRepository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(key -> summaryOf(key, now))
                .toList();
    }

    private ServiceApiKeySummary summaryOf(ServiceApiKey key, LocalDateTime now) {
        return new ServiceApiKeySummary(key.getKeyId(), key.getName(), key.getScope(), key.getCreatedAt(),
                key.getExpiresAt(), key.getRevokedAt(), key.getLastUsedAt(), key.isActiveAt(now), key.expiresSoonAt(now));
    }
}
