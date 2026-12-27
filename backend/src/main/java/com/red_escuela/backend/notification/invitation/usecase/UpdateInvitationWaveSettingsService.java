package com.red_escuela.backend.notification.invitation.usecase;

import com.red_escuela.backend.notification.invitation.domain.InvitationTemporaryPasswordValidity;
import com.red_escuela.backend.notification.invitation.dto.InvitationWaveSettingsResponse;
import com.red_escuela.backend.notification.invitation.dto.UpdateInvitationWaveSettingsCommand;
import com.red_escuela.backend.notification.invitation.specialist.InvitationTemporaryPasswordValiditySettings;
import com.red_escuela.backend.notification.invitation.specialist.InvitationWaveSettingsResponseFactory;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateInvitationWaveSettingsService implements UpdateInvitationWaveSettingsUseCase {

    private final InvitationTemporaryPasswordValiditySettings validitySettings;
    private final InvitationWaveSettingsResponseFactory responseFactory;

    public UpdateInvitationWaveSettingsService(InvitationTemporaryPasswordValiditySettings validitySettings,
                                               InvitationWaveSettingsResponseFactory responseFactory) {
        this.validitySettings = validitySettings;
        this.responseFactory = responseFactory;
    }

    @Override
    public InvitationWaveSettingsResponse updateInvitationWaveSettings(UpdateInvitationWaveSettingsCommand command) {
        InvitationTemporaryPasswordValidity validity = InvitationTemporaryPasswordValidity.ofDays(command.temporaryPasswordValidityDays());
        validitySettings.update(validity);
        return responseFactory.createCurrentSettings();
    }
}
