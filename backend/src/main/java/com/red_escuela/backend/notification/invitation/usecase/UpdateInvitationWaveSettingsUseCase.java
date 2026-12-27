package com.red_escuela.backend.notification.invitation.usecase;

import com.red_escuela.backend.notification.invitation.dto.InvitationWaveSettingsResponse;
import com.red_escuela.backend.notification.invitation.dto.UpdateInvitationWaveSettingsCommand;

public interface UpdateInvitationWaveSettingsUseCase {
    InvitationWaveSettingsResponse updateInvitationWaveSettings(UpdateInvitationWaveSettingsCommand command);
}
