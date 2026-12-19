package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.EmailVerificationSender;
import org.springframework.stereotype.Service;

@Service
public class OwnEmailVerificationResender {

    private final CurrentActorFinder currentActorFinder;
    private final EmailVerificationSender emailVerificationSender;

    public OwnEmailVerificationResender(CurrentActorFinder currentActorFinder, EmailVerificationSender emailVerificationSender) {
        this.currentActorFinder = currentActorFinder;
        this.emailVerificationSender = emailVerificationSender;
    }

    public void resend() {
        emailVerificationSender.sendVerificationToStudent(currentActorFinder.currentStudentId());
    }
}
