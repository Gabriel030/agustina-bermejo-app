package com.red_escuela.backend.notification.invitation.usecase;

import com.red_escuela.backend.notification.invitation.dto.InvitationWaveSettingsResponse;
import com.red_escuela.backend.notification.invitation.specialist.InvitationWaveSettingsResponseFactory;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetInvitationWaveSettingsService implements GetInvitationWaveSettingsUseCase {

    private final InvitationWaveSettingsResponseFactory responseFactory;

    public GetInvitationWaveSettingsService(InvitationWaveSettingsResponseFactory responseFactory) {
        this.responseFactory = responseFactory;
    }

    @Override
    public InvitationWaveSettingsResponse getInvitationWaveSettings() {
        return responseFactory.createCurrentSettings();
    }
}
