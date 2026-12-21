package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.PasskeyLoginOptionsResponse;
import com.red_escuela.backend.identity.service.PasskeyLoginOptionsTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class StartPasskeyLoginService implements StartPasskeyLoginUseCase {
    private final PasskeyLoginOptionsTransaction passkeyLoginOptionsTransaction;

    public StartPasskeyLoginService(PasskeyLoginOptionsTransaction passkeyLoginOptionsTransaction) {
        this.passkeyLoginOptionsTransaction = passkeyLoginOptionsTransaction;
    }

    @Override
    public PasskeyLoginOptionsResponse startLogin(String ipAddress) {
        return passkeyLoginOptionsTransaction.start(ipAddress);
    }
}
