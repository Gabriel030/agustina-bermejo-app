package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.PasskeyLoginCommand;
import com.red_escuela.backend.identity.service.PasskeyLoginVerificationTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FinishPasskeyLoginService implements FinishPasskeyLoginUseCase {
    private final PasskeyLoginVerificationTransaction passkeyLoginVerificationTransaction;

    public FinishPasskeyLoginService(PasskeyLoginVerificationTransaction passkeyLoginVerificationTransaction) {
        this.passkeyLoginVerificationTransaction = passkeyLoginVerificationTransaction;
    }

    @Override
    public AuthTokens finishLogin(PasskeyLoginCommand command) {
        return passkeyLoginVerificationTransaction.verify(command);
    }
}
