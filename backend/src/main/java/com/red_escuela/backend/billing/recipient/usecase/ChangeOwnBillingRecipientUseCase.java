package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.dto.ChangeBillingRecipientRequest;

public interface ChangeOwnBillingRecipientUseCase {
    BillingRecipientResponse changeOwnBillingRecipient(ChangeBillingRecipientRequest request);
}
