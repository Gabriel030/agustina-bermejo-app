package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.events.CreditNoteIssuedEvent;
import com.red_escuela.backend.billing.note.domain.CreditNoteReason;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WaitlistExpiryRefundListener {
    static final String HANDLER = "WaitlistExpiryRefundListener.requestRefundOfWaitlistCreditNote";

    private static final Set<String> REFUNDED_REASONS = Set.of(CreditNoteReason.WAITLIST_EXPIRED.name(), CreditNoteReason.EXAM_BOARD_CANCELLED.name());

    private final ProcessedEffectGuard effectGuard;
    private final WaitlistExpiryRefundRequester requester;

    public WaitlistExpiryRefundListener(ProcessedEffectGuard effectGuard, WaitlistExpiryRefundRequester requester) {
        this.effectGuard = effectGuard;
        this.requester = requester;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @ApplicationModuleListener
    public void requestRefundOfWaitlistCreditNote(CreditNoteIssuedEvent event) {
        if (!REFUNDED_REASONS.contains(event.reason())) {
            return;
        }
        effectGuard.runEffectOnce(event, HANDLER, () -> requester.requestRefundOf(event));
    }
}
