package com.red_escuela.backend.identity.usecase.emailverification;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.EmailVerificationSender;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ResendOwnEmailVerificationService implements ResendOwnEmailVerificationUseCase {

    private final CurrentActorFinder currentActorFinder;
    private final EmailVerificationSender emailVerificationSender;

    public ResendOwnEmailVerificationService(CurrentActorFinder currentActorFinder, EmailVerificationSender emailVerificationSender) {
        this.currentActorFinder = currentActorFinder;
        this.emailVerificationSender = emailVerificationSender;
    }

    @Override
    public void resend() {
        emailVerificationSender.sendVerificationToStudent(currentActorFinder.currentStudentId());
    }
}
