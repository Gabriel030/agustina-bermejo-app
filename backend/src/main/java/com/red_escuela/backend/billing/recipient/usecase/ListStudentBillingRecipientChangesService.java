package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientChangeResponse;
import com.red_escuela.backend.billing.recipient.service.BillingRecipientChangeReader;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class ListStudentBillingRecipientChangesService implements ListStudentBillingRecipientChangesUseCase {

    private final BillingRecipientChangeReader reader;

    public ListStudentBillingRecipientChangesService(BillingRecipientChangeReader reader) {
        this.reader = reader;
    }

    @Override
    public List<BillingRecipientChangeResponse> listStudentBillingRecipientChanges(Long studentId) {
        return reader.readForStudent(studentId);
    }
}
