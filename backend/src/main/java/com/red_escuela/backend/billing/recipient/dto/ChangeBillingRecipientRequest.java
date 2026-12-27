package com.red_escuela.backend.billing.recipient.dto;

import com.red_escuela.backend.billing.recipient.domain.BillingDocumentType;
import com.red_escuela.backend.billing.recipient.domain.BillingRecipientMode;
import com.red_escuela.backend.billing.recipient.domain.BillingRecipientValues;
import com.red_escuela.backend.billing.recipient.domain.VatCondition;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.lang.Nullable;

public record ChangeBillingRecipientRequest(@NotNull BillingRecipientMode mode, @Nullable @Size(max = 200) String legalName,
        @Nullable BillingDocumentType documentType, @Nullable @Size(max = 20) String documentNumber, @Nullable VatCondition vatCondition,
        @Nullable @Size(max = 300) String fiscalAddress, @Nullable @Email @Size(max = 254) String email,
        @Nullable @Size(max = 500) String reason) {

    public BillingRecipientValues toValues() {
        if (mode == BillingRecipientMode.SELF) {
            return BillingRecipientValues.self();
        }
        return BillingRecipientValues.thirdParty(legalName, documentType, documentNumber, vatCondition, fiscalAddress, email);
    }

    public String trimmedReason() {
        return reason == null || reason.isBlank() ? null : reason.trim();
    }
}
