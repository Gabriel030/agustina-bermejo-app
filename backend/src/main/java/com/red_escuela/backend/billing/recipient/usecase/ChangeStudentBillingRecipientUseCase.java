package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.dto.ChangeBillingRecipientRequest;

public interface ChangeStudentBillingRecipientUseCase {
    BillingRecipientResponse changeStudentBillingRecipient(Long studentId, ChangeBillingRecipientRequest request);
}
