package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.service.BillingRecipientReader;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetOwnBillingRecipientService implements GetOwnBillingRecipientUseCase {

    private final CurrentActorFinder actorFinder;
    private final BillingRecipientReader reader;

    public GetOwnBillingRecipientService(CurrentActorFinder actorFinder, BillingRecipientReader reader) {
        this.actorFinder = actorFinder;
        this.reader = reader;
    }

    @Override
    public BillingRecipientResponse getOwnBillingRecipient() {
        return reader.readForStudent(actorFinder.currentStudentId());
    }
}
