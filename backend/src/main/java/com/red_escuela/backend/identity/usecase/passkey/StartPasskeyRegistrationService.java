package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsCommand;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsResponse;
import com.red_escuela.backend.identity.service.PasskeyRegistrationOptionsTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class StartPasskeyRegistrationService implements StartPasskeyRegistrationUseCase {
    private final PasskeyRegistrationOptionsTransaction passkeyRegistrationOptionsTransaction;

    public StartPasskeyRegistrationService(PasskeyRegistrationOptionsTransaction passkeyRegistrationOptionsTransaction) {
        this.passkeyRegistrationOptionsTransaction = passkeyRegistrationOptionsTransaction;
    }

    @Override
    public PasskeyRegistrationOptionsResponse startRegistration(PasskeyRegistrationOptionsCommand command) {
        return passkeyRegistrationOptionsTransaction.start(command);
    }
}
