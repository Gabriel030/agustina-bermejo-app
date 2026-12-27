package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientChangeResponse;
import java.util.List;

public interface ListStudentBillingRecipientChangesUseCase {
    List<BillingRecipientChangeResponse> listStudentBillingRecipientChanges(Long studentId);
}
