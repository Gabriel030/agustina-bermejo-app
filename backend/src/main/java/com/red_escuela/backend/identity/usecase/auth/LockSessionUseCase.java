package com.red_escuela.backend.identity.usecase.auth;

public interface LockSessionUseCase {
    void lock(String rawRefreshToken);
}
