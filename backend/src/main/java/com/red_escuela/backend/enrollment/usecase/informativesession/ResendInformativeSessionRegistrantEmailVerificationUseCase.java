package com.red_escuela.backend.enrollment.usecase.informativesession;

public interface ResendInformativeSessionRegistrantEmailVerificationUseCase {
    void resend(Long sessionId, Long registrantId);
}
