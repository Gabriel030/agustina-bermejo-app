package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeySettingsCommand;
import com.red_escuela.backend.identity.dto.PasskeySettingsResponse;

public interface UpdatePasskeySettingsUseCase {
    PasskeySettingsResponse updateSettings(PasskeySettingsCommand command);
}
