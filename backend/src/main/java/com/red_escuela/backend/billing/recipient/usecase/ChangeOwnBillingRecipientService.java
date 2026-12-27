package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.dto.ChangeBillingRecipientRequest;
import com.red_escuela.backend.billing.recipient.exception.BillingRecipientMinorNotAllowedException;
import com.red_escuela.backend.billing.recipient.service.BillingRecipientRecorder;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.PersonBillingIdentity;
import com.red_escuela.backend.identity.api.PersonBillingIdentityFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeOwnBillingRecipientService implements ChangeOwnBillingRecipientUseCase {

    private final CurrentActorFinder actorFinder;
    private final PersonBillingIdentityFinder identityFinder;
    private final BillingRecipientRecorder recorder;

    public ChangeOwnBillingRecipientService(CurrentActorFinder actorFinder, PersonBillingIdentityFinder identityFinder,
            BillingRecipientRecorder recorder) {
        this.actorFinder = actorFinder;
        this.identityFinder = identityFinder;
        this.recorder = recorder;
    }

    @Override
    public BillingRecipientResponse changeOwnBillingRecipient(ChangeBillingRecipientRequest request) {
        PersonBillingIdentity identity = identityFinder.findByStudentId(actorFinder.currentStudentId());
        if (identity.minor()) {
            throw new BillingRecipientMinorNotAllowedException();
        }
        return recorder.record(identity, request.toValues(), request.trimmedReason());
    }
}
