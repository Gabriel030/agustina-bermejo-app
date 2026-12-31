package com.red_escuela.backend.website.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.website.domain.IssueServiceApiKeyCommand;
import com.red_escuela.backend.website.domain.IssuedServiceApiKey;
import com.red_escuela.backend.website.domain.ServiceApiKeyToken;
import com.red_escuela.backend.website.entity.ServiceApiKey;
import com.red_escuela.backend.website.exception.ActiveServiceKeyLimitExceededException;
import com.red_escuela.backend.website.repository.ServiceApiKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ServiceApiKeyIssuer {

    private static final int ACTIVE_KEYS_PER_SCOPE = 2;

    private final ServiceApiKeyRepository serviceApiKeyRepository;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public ServiceApiKeyIssuer(ServiceApiKeyRepository serviceApiKeyRepository, CurrentActorFinder currentActorFinder,
                               AuditTrail auditTrail, Clock clock) {
        this.serviceApiKeyRepository = serviceApiKeyRepository;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public IssuedServiceApiKey issueServiceApiKey(IssueServiceApiKeyCommand command) {
        serviceApiKeyRepository.lockIssuanceOfScope(command.scope().name());
        LocalDateTime now = LocalDateTime.now(clock);
        if (serviceApiKeyRepository.countByScopeAndRevokedAtIsNullAndExpiresAtAfter(command.scope(), now) >= ACTIVE_KEYS_PER_SCOPE) {
            throw new ActiveServiceKeyLimitExceededException();
        }
        ServiceApiKeyToken token = ServiceApiKeyToken.generate();
        ServiceApiKey key = serviceApiKeyRepository.save(ServiceApiKey.issue(token.keyId(), token.secretHash(),
                command.name().strip(), command.scope(), currentActorFinder.currentPersonId(), now));
        auditTrail.record(new AuditRecord(AuditAction.SERVICE_API_KEY_ISSUED, AuditEntityType.SERVICE_API_KEY,
                key.getId(), null, key.getKeyId() + " " + key.getScope().authority(), key.getName()));
        return new IssuedServiceApiKey(token.keyId(), token.value());
    }
}
