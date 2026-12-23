package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;

public interface GetStudentBillingRecipientUseCase {
    BillingRecipientResponse getStudentBillingRecipient(Long studentId);
}
