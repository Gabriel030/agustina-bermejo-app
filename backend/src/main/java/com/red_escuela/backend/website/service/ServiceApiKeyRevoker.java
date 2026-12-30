package com.red_escuela.backend.website.service;

import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.website.entity.ServiceApiKey;
import com.red_escuela.backend.website.exception.ServiceApiKeyNotFoundException;
import com.red_escuela.backend.website.repository.ServiceApiKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ServiceApiKeyRevoker {

    private final ServiceApiKeyRepository serviceApiKeyRepository;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public ServiceApiKeyRevoker(ServiceApiKeyRepository serviceApiKeyRepository, AuditTrail auditTrail, Clock clock) {
        this.serviceApiKeyRepository = serviceApiKeyRepository;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void revokeServiceApiKey(String keyId) {
        ServiceApiKey key = serviceApiKeyRepository.findByKeyId(keyId)
                .orElseThrow(() -> new ServiceApiKeyNotFoundException(keyId));
        if (key.getRevokedAt() != null) {
            return;
        }
        key.revoke(LocalDateTime.now(clock));
        auditTrail.record(new AuditRecord(AuditAction.SERVICE_API_KEY_REVOKED, AuditEntityType.SERVICE_API_KEY,
                key.getId(), key.getKeyId() + " " + key.getScope().authority(), null, key.getName()));
    }
}
