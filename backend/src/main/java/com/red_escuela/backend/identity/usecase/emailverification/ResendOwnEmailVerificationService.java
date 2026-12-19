package com.red_escuela.backend.identity.usecase.emailverification;

import com.red_escuela.backend.identity.service.OwnEmailVerificationResender;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ResendOwnEmailVerificationService implements ResendOwnEmailVerificationUseCase {

    private final OwnEmailVerificationResender ownEmailVerificationResender;

    public ResendOwnEmailVerificationService(OwnEmailVerificationResender ownEmailVerificationResender) {
        this.ownEmailVerificationResender = ownEmailVerificationResender;
    }

    @Override
    public void resend() {
        ownEmailVerificationResender.resend();
    }
}
