package com.red_escuela.backend.shared.audit.service;

import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditLogEntry;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import com.red_escuela.backend.shared.audit.AuditRecord;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class AuditTrail {

    private static final String ROLE_PREFIX = "ROLE_";
    private static final int MAX_REASON_LENGTH = 500;

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public AuditTrail(AuditLogRepository auditLogRepository, Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditRecord record) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean authenticated = authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        save(record, authenticated ? actorId(authentication) : null,
                authenticated ? actorRole(authentication) : null);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAsSystem(AuditRecord record) {
        save(record, null, null);
    }

    private void save(AuditRecord record, Long actorPersonId, String actorRole) {
        auditLogRepository.save(AuditLogEntry.builder()
                .occurredAt(LocalDateTime.now(clock))
                .actorPersonId(actorPersonId)
                .actorRole(actorRole)
                .action(record.action())
                .entityType(record.entityType())
                .entityId(record.entityId())
                .beforeValue(record.beforeValue())
                .afterValue(record.afterValue())
                .reason(truncatedReason(record.reason()))
                .build());
    }

    private static String truncatedReason(String reason) {
        return reason == null || reason.length() <= MAX_REASON_LENGTH ? reason : reason.substring(0, MAX_REASON_LENGTH);
    }

    private static Long actorId(Authentication authentication) {
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String actorRole(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith(ROLE_PREFIX))
                .map(authority -> authority.substring(ROLE_PREFIX.length()))
                .toList();
        return roles.stream()
                .sorted()
                .findFirst()
                .orElse(null);
    }
}
