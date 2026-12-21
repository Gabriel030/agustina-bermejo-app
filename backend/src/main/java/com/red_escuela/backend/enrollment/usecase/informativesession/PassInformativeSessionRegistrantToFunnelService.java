package com.red_escuela.backend.enrollment.usecase.informativesession;

import com.red_escuela.backend.enrollment.service.InformativeSessionRegistrantFunnelPasser;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PassInformativeSessionRegistrantToFunnelService implements PassInformativeSessionRegistrantToFunnelUseCase {

    private final InformativeSessionRegistrantFunnelPasser funnelPasser;

    public PassInformativeSessionRegistrantToFunnelService(InformativeSessionRegistrantFunnelPasser funnelPasser) {
        this.funnelPasser = funnelPasser;
    }

    @Override
    public void pass(Long sessionId, Long registrantId) {
        funnelPasser.pass(sessionId, registrantId);
    }
}
