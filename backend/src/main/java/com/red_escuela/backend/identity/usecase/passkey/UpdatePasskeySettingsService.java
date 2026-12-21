package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeySettingsCommand;
import com.red_escuela.backend.identity.dto.PasskeySettingsResponse;
import com.red_escuela.backend.identity.service.PasskeySettingsTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdatePasskeySettingsService implements UpdatePasskeySettingsUseCase {
    private final PasskeySettingsTransaction passkeySettingsTransaction;

    public UpdatePasskeySettingsService(PasskeySettingsTransaction passkeySettingsTransaction) {
        this.passkeySettingsTransaction = passkeySettingsTransaction;
    }

    @Override
    public PasskeySettingsResponse updateSettings(PasskeySettingsCommand command) {
        return passkeySettingsTransaction.update(command);
    }
}
