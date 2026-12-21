package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.exception.RegistrantEmailResendTooSoonException;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditLatestOccurrence;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class RegistrantEmailResendCooldown {

    private static final Duration COOLDOWN = Duration.ofMinutes(10);

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public RegistrantEmailResendCooldown(AuditLogRepository auditLogRepository, Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Map<Long, LocalDateTime> pendingByPersonId(Collection<Long> personIds) {
        Map<Long, LocalDateTime> pending = new HashMap<>();
        if (personIds.isEmpty()) {
            return pending;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<AuditLatestOccurrence> latest = auditLogRepository.findLatestOccurrences(
                AuditAction.EMAIL_VERIFICATION_RESENT_BY_STAFF, AuditEntityType.PERSON, personIds);
        for (AuditLatestOccurrence occurrence : latest) {
            LocalDateTime nextResendAt = occurrence.getOccurredAt().plus(COOLDOWN);
            if (nextResendAt.isAfter(now)) {
                pending.put(occurrence.getEntityId(), nextResendAt);
            }
        }
        return pending;
    }

    @Transactional(readOnly = true)
    public void requireElapsed(Long personId) {
        LocalDateTime nextResendAt = pendingByPersonId(List.of(personId)).get(personId);
        if (nextResendAt != null) {
            throw new RegistrantEmailResendTooSoonException(nextResendAt, Duration.between(LocalDateTime.now(clock), nextResendAt));
        }
    }
}
