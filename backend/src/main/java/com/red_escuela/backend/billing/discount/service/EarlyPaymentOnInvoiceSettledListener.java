package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.account.service.InvoiceSettlementQueryService;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentEvent;
import com.red_escuela.backend.billing.invoice.domain.event.InvoicePaidDomainEvent;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class EarlyPaymentOnInvoiceSettledListener {
    private static final String HANDLER_NAME = "EarlyPaymentOnInvoiceSettledListener";

    private final EarlyPaymentCreditGranter granter;
    private final InvoiceSettlementQueryService settlementQuery;
    private final ProcessedEffectGuard effectGuard;

    public EarlyPaymentOnInvoiceSettledListener(EarlyPaymentCreditGranter granter, InvoiceSettlementQueryService settlementQuery, ProcessedEffectGuard effectGuard) {
        this.granter = granter;
        this.settlementQuery = settlementQuery;
        this.effectGuard = effectGuard;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @ApplicationModuleListener
    public void grantEarlyPaymentCreditOfSettledInvoice(InvoicePaidDomainEvent event) {
        if (!InvoicePaymentEvent.FULL_PAYMENT_ALLOCATED.name().equals(event.cause())) {
            return;
        }
        effectGuard.runEffectOnce(event, HANDLER_NAME, () -> grantCredits(event));
    }

    private void grantCredits(InvoicePaidDomainEvent event) {
        settlementQuery.findCurrentSettlementOfInvoice(event.invoiceId())
                .ifPresent(settlement -> granter.grantCreditsOfSettledInvoice(event.invoiceId(), settlement));
    }
}
