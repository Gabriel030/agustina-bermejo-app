package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.service.SessionLockTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class LockSessionService implements LockSessionUseCase {
    private final SessionLockTransaction sessionLockTransaction;

    public LockSessionService(SessionLockTransaction sessionLockTransaction) {
        this.sessionLockTransaction = sessionLockTransaction;
    }

    @Override
    public void lock(String rawRefreshToken) {
        sessionLockTransaction.lock(rawRefreshToken);
    }
}
