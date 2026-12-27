package com.red_escuela.backend.notification.broadcast.specialist;

import com.red_escuela.backend.notification.broadcast.domain.BroadcastCategory;
import com.red_escuela.backend.notification.broadcast.domain.ConsentChannel;
import com.red_escuela.backend.notification.broadcast.domain.ConsentSource;
import com.red_escuela.backend.notification.delivery.domain.EmailUndeliverableEvent;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class UndeliverableEmailConsentListener {
    static final String HANDLER = "UndeliverableEmailConsentListener.revokeEmailConsent";

    private final ProcessedEffectGuard effectGuard;
    private final ContactConsentLedger consentLedger;

    public UndeliverableEmailConsentListener(ProcessedEffectGuard effectGuard, ContactConsentLedger consentLedger) {
        this.effectGuard = effectGuard;
        this.consentLedger = consentLedger;
    }

    @ApplicationModuleListener
    public void revokeEmailConsent(EmailUndeliverableEvent event) {
        effectGuard.runEffectOnce(event, HANDLER, () -> revokeEveryCategory(event));
    }

    private void revokeEveryCategory(EmailUndeliverableEvent event) {
        String evidence = event.reportedAs().name();
        Arrays.stream(BroadcastCategory.values())
                .forEach(category -> consentLedger.recordConsent(
                        event.personId(), ConsentChannel.EMAIL, category, false, ConsentSource.PROVIDER_EVENT, evidence));
    }
}
