package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.platform.api.WhatsAppDailyLimitResolver;
import com.red_escuela.backend.platform.domain.WhatsAppDailyLimitChange;
import com.red_escuela.backend.platform.entity.WhatsAppApiLimit;
import com.red_escuela.backend.platform.exception.WhatsappDailyLimitUnchangedException;
import com.red_escuela.backend.platform.repository.WhatsAppApiLimitRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class WhatsAppDailyLimitChanger {

    private static final long AUDIT_ENTITY_ID = 1L;

    private final WhatsAppApiLimitRepository limitRepository;
    private final WhatsAppDailyLimitResolver limitResolver;
    private final FeatureChangeReasonValidator reasonValidator;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public WhatsAppDailyLimitChanger(WhatsAppApiLimitRepository limitRepository, WhatsAppDailyLimitResolver limitResolver,
                                     FeatureChangeReasonValidator reasonValidator, CurrentActorFinder currentActorFinder,
                                     AuditTrail auditTrail, Clock clock) {
        this.limitRepository = limitRepository;
        this.limitResolver = limitResolver;
        this.reasonValidator = reasonValidator;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void change(WhatsAppDailyLimitChange change) {
        String reason = reasonValidator.requireValidReason(change.reason());
        WhatsAppApiLimit limit = limitRepository.findForUpdate().orElseThrow();
        int before = limitResolver.current();
        if (before == change.dailyLimit()) {
            throw new WhatsappDailyLimitUnchangedException(before);
        }
        limit.changeTo(change.dailyLimit(), LocalDateTime.now(clock), currentActorFinder.currentPersonId());
        limitRepository.saveAndFlush(limit);
        auditTrail.record(new AuditRecord(
                AuditAction.WHATSAPP_DAILY_LIMIT_CHANGED,
                AuditEntityType.INSTITUTE_SETTING,
                AUDIT_ENTITY_ID,
                String.valueOf(before),
                String.valueOf(change.dailyLimit()),
                reason));
    }
}
