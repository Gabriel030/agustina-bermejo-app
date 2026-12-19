package com.red_escuela.backend.enrollment.usecase.informativesession;

import com.red_escuela.backend.enrollment.service.InformativeSessionRegistrantEmailResender;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ResendInformativeSessionRegistrantEmailVerificationService implements ResendInformativeSessionRegistrantEmailVerificationUseCase {

    private final InformativeSessionRegistrantEmailResender informativeSessionRegistrantEmailResender;

    public ResendInformativeSessionRegistrantEmailVerificationService(InformativeSessionRegistrantEmailResender informativeSessionRegistrantEmailResender) {
        this.informativeSessionRegistrantEmailResender = informativeSessionRegistrantEmailResender;
    }

    @Override
    public void resend(Long sessionId, Long registrantId) {
        informativeSessionRegistrantEmailResender.resend(sessionId, registrantId);
    }
}
