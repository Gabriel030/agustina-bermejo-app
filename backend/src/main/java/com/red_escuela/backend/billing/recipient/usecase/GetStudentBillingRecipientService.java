package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.service.BillingRecipientReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetStudentBillingRecipientService implements GetStudentBillingRecipientUseCase {

    private final BillingRecipientReader reader;

    public GetStudentBillingRecipientService(BillingRecipientReader reader) {
        this.reader = reader;
    }

    @Override
    public BillingRecipientResponse getStudentBillingRecipient(Long studentId) {
        return reader.readForStudent(studentId);
    }
}
