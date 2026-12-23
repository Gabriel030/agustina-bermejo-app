package com.red_escuela.backend.notification.invitation.dto;

import com.red_escuela.backend.notification.invitation.domain.InvitationTemporaryPasswordValidity;
import com.red_escuela.backend.shared.validation.SelfValidatingRequest;

public record UpdateInvitationWaveSettingsCommand(Integer temporaryPasswordValidityDays) implements SelfValidatingRequest {

    public UpdateInvitationWaveSettingsCommand {
        InvitationTemporaryPasswordValidity.ofDays(temporaryPasswordValidityDays);
    }
}
