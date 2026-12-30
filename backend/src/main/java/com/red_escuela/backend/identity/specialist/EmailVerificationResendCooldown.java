package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.exception.EmailVerificationResendTooSoonException;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class EmailVerificationResendCooldown {

    private static final Duration COOLDOWN = Duration.ofMinutes(10);

    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public EmailVerificationResendCooldown(AuditLogRepository auditLogRepository, Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.clock = clock;
    }

    public void requireElapsed(Long personId) {
        LocalDateTime now = LocalDateTime.now(clock);
        auditLogRepository.findLatestOccurrences(AuditAction.EMAIL_VERIFICATION_RESENT_BY_STAFF,
                        AuditEntityType.PERSON, List.of(personId))
                .stream()
                .map(occurrence -> occurrence.getOccurredAt().plus(COOLDOWN))
                .filter(nextResendAt -> nextResendAt.isAfter(now))
                .findFirst()
                .ifPresent(nextResendAt -> {
                    throw new EmailVerificationResendTooSoonException(nextResendAt, Duration.between(now, nextResendAt));
                });
    }
}
