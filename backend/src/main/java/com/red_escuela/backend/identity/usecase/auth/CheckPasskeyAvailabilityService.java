package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.PasskeyAvailabilityResponse;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CheckPasskeyAvailabilityService implements CheckPasskeyAvailabilityUseCase {

    private final PasskeySettings passkeySettings;

    public CheckPasskeyAvailabilityService(PasskeySettings passkeySettings) {
        this.passkeySettings = passkeySettings;
    }

    @Override
    public PasskeyAvailabilityResponse checkAvailability() {
        return new PasskeyAvailabilityResponse(passkeySettings.enabled());
    }
}
