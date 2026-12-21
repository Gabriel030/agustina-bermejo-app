package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyItemResponse;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationCommand;
import com.red_escuela.backend.identity.service.PasskeyRegistrationVerificationTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FinishPasskeyRegistrationService implements FinishPasskeyRegistrationUseCase {
    private final PasskeyRegistrationVerificationTransaction passkeyRegistrationVerificationTransaction;

    public FinishPasskeyRegistrationService(PasskeyRegistrationVerificationTransaction passkeyRegistrationVerificationTransaction) {
        this.passkeyRegistrationVerificationTransaction = passkeyRegistrationVerificationTransaction;
    }

    @Override
    public PasskeyItemResponse finishRegistration(PasskeyRegistrationCommand command) {
        return passkeyRegistrationVerificationTransaction.verify(command);
    }
}
