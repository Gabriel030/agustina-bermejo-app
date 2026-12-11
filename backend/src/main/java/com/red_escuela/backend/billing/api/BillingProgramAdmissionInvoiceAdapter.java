package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.invoice.service.ProgramAdmissionInvoiceIssuer;
import com.red_escuela.backend.enrollment.api.ProgramAdmissionInvoicePort;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BillingProgramAdmissionInvoiceAdapter implements ProgramAdmissionInvoicePort {

    private final ProgramAdmissionInvoiceIssuer issuer;
    private final CurrentBillingModePort billingMode;

    public BillingProgramAdmissionInvoiceAdapter(ProgramAdmissionInvoiceIssuer issuer, CurrentBillingModePort billingMode) {
        this.issuer = issuer;
        this.billingMode = billingMode;
    }

    @Override
    public Optional<Long> issueAdmissionInvoice(Long studentId, Long programId, Long programCohortId) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return Optional.empty();
        }
        return Optional.of(issuer.issueAdmissionInvoice(studentId, programId, programCohortId).getId());
    }
}
