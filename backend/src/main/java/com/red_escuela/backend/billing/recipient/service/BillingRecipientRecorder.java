package com.red_escuela.backend.billing.recipient.service;

import com.red_escuela.backend.billing.recipient.domain.BillingRecipientChange;
import com.red_escuela.backend.billing.recipient.domain.BillingRecipientProfile;
import com.red_escuela.backend.billing.recipient.domain.BillingRecipientValues;
import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.repository.BillingRecipientChangeRepository;
import com.red_escuela.backend.billing.recipient.repository.BillingRecipientProfileRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.PersonBillingIdentity;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BillingRecipientRecorder {

    private final BillingRecipientProfileRepository profileRepository;
    private final BillingRecipientChangeRepository changeRepository;
    private final CurrentActorFinder actorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public BillingRecipientRecorder(BillingRecipientProfileRepository profileRepository, BillingRecipientChangeRepository changeRepository,
            CurrentActorFinder actorFinder, AuditTrail auditTrail, Clock clock) {
        this.profileRepository = profileRepository;
        this.changeRepository = changeRepository;
        this.actorFinder = actorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public BillingRecipientResponse record(PersonBillingIdentity identity, BillingRecipientValues newValues, String reason) {
        Optional<BillingRecipientProfile> existing = profileRepository.findByPersonId(identity.personId());
        BillingRecipientValues previousValues = existing.map(BillingRecipientProfile::values).orElseGet(BillingRecipientValues::self);
        if (!previousValues.equals(newValues)) {
            saveChange(identity, existing, previousValues, newValues, reason);
        }
        return BillingRecipientResponse.presenting(newValues, identity);
    }

    private void saveChange(PersonBillingIdentity identity, Optional<BillingRecipientProfile> existing, BillingRecipientValues previousValues,
            BillingRecipientValues newValues, String reason) {
        LocalDateTime now = LocalDateTime.now(clock);
        BillingRecipientProfile profile = existing.orElseGet(() -> BillingRecipientProfile.create(identity.personId(), previousValues, now));
        profile.replaceWith(newValues, now);
        BillingRecipientProfile saved = profileRepository.saveAndFlush(profile);
        changeRepository.save(BillingRecipientChange.record(saved.getId(), actorFinder.currentPersonId(), now, reason, previousValues, newValues));
        auditTrail.record(new AuditRecord(AuditAction.BILLING_RECIPIENT_CHANGED, AuditEntityType.BILLING_RECIPIENT_PROFILE, saved.getId(),
                previousValues.toAuditText(), newValues.toAuditText(), reason));
    }
}
