package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.events.CreditNoteIssuedEvent;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class WaitlistExpiryRefundListener {
    static final String HANDLER = "WaitlistExpiryRefundListener.requestRefundOfWaitlistCreditNote";

    private final ProcessedEffectGuard effectGuard;
    private final WaitlistExpiryRefundRequester requester;

    public WaitlistExpiryRefundListener(ProcessedEffectGuard effectGuard, WaitlistExpiryRefundRequester requester) {
        this.effectGuard = effectGuard;
        this.requester = requester;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @ApplicationModuleListener
    public void requestRefundOfWaitlistCreditNote(CreditNoteIssuedEvent event) {
        if (!CreditNoteReason.WAITLIST_EXPIRED.name().equals(event.reason())) {
            return;
        }
        effectGuard.runEffectOnce(event, HANDLER, () -> requester.requestRefundOf(event));
    }
}
