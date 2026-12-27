package com.red_escuela.backend.billing.recipient.dto;

import com.red_escuela.backend.billing.recipient.domain.BillingDocumentType;
import com.red_escuela.backend.billing.recipient.domain.BillingRecipientMode;
import com.red_escuela.backend.billing.recipient.domain.BillingRecipientValues;
import com.red_escuela.backend.billing.recipient.domain.VatCondition;
import com.red_escuela.backend.identity.api.PersonBillingIdentity;
import org.springframework.lang.Nullable;

public record BillingRecipientResponse(BillingRecipientMode mode, @Nullable String legalName, @Nullable BillingDocumentType documentType,
        @Nullable String documentNumber, @Nullable VatCondition vatCondition, @Nullable String fiscalAddress, @Nullable String email) {

    public static BillingRecipientResponse presenting(BillingRecipientValues values, PersonBillingIdentity identity) {
        if (values.mode() == BillingRecipientMode.SELF) {
            return ofSelf(identity.fullName(), identity.dni());
        }
        return from(values);
    }

    public static BillingRecipientResponse from(BillingRecipientValues values) {
        return new BillingRecipientResponse(values.mode(), values.legalName(), values.documentType(), values.documentNumber(),
                values.vatCondition(), values.fiscalAddress(), values.email());
    }

    public static BillingRecipientResponse ofSelf(String fullName, @Nullable String dni) {
        BillingDocumentType documentType = dni == null ? null : BillingDocumentType.DNI;
        return new BillingRecipientResponse(BillingRecipientMode.SELF, fullName, documentType, dni, null, null, null);
    }
}
