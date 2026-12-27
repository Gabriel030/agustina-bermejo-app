package com.red_escuela.backend.billing.recipient.usecase;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.dto.ChangeBillingRecipientRequest;
import com.red_escuela.backend.billing.recipient.service.BillingRecipientRecorder;
import com.red_escuela.backend.identity.api.PersonBillingIdentity;
import com.red_escuela.backend.identity.api.PersonBillingIdentityFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeStudentBillingRecipientService implements ChangeStudentBillingRecipientUseCase {

    private final PersonBillingIdentityFinder identityFinder;
    private final BillingRecipientRecorder recorder;

    public ChangeStudentBillingRecipientService(PersonBillingIdentityFinder identityFinder, BillingRecipientRecorder recorder) {
        this.identityFinder = identityFinder;
        this.recorder = recorder;
    }

    @Override
    public BillingRecipientResponse changeStudentBillingRecipient(Long studentId, ChangeBillingRecipientRequest request) {
        PersonBillingIdentity identity = identityFinder.findByStudentId(studentId);
        return recorder.record(identity, request.toValues(), request.trimmedReason());
    }
}
