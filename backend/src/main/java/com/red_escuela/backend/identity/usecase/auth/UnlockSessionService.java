package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.SessionUnlockCommand;
import com.red_escuela.backend.identity.service.SessionUnlockTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UnlockSessionService implements UnlockSessionUseCase {
    private final SessionUnlockTransaction sessionUnlockTransaction;

    public UnlockSessionService(SessionUnlockTransaction sessionUnlockTransaction) {
        this.sessionUnlockTransaction = sessionUnlockTransaction;
    }

    @Override
    public AuthTokens unlock(SessionUnlockCommand command) {
        return sessionUnlockTransaction.unlock(command);
    }
}
