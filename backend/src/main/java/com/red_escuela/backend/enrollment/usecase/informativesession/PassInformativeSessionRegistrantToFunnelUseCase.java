package com.red_escuela.backend.enrollment.usecase.informativesession;

public interface PassInformativeSessionRegistrantToFunnelUseCase {
    void pass(Long sessionId, Long registrantId);
}
