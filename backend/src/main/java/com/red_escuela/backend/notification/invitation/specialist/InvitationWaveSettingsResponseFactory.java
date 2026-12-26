package com.red_escuela.backend.notification.invitation.specialist;

import com.red_escuela.backend.notification.broadcast.specialist.BroadcastDispatchSettings;
import com.red_escuela.backend.notification.invitation.dto.InvitationWaveSendWindow;
import com.red_escuela.backend.notification.invitation.dto.InvitationWaveSettingsResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class InvitationWaveSettingsResponseFactory {

    private final InvitationWaveSettings settings;
    private final BroadcastDispatchSettings dispatchSettings;
    private final InvitationTemporaryPasswordValiditySettings validitySettings;
    private final String zone;

    public InvitationWaveSettingsResponseFactory(InvitationWaveSettings settings, BroadcastDispatchSettings dispatchSettings,
                                                 InvitationTemporaryPasswordValiditySettings validitySettings,
                                                 @Value("${app.timezone}") String zone) {
        this.settings = settings;
        this.dispatchSettings = dispatchSettings;
        this.validitySettings = validitySettings;
        this.zone = zone;
    }

    public InvitationWaveSettingsResponse createCurrentSettings() {
        return new InvitationWaveSettingsResponse(settings.globalDailyLimit(), dispatchSettings.maxPerRun(),
                settings.maxRecipients(), new InvitationWaveSendWindow(dispatchSettings.window().start().toString(),
                dispatchSettings.window().end().toString(), zone), validitySettings.read().days());
    }
}
