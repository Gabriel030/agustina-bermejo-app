package com.red_escuela.backend.identity.usecase.passkey;

public interface RemovePasskeyUseCase {
    void removePasskey(Long personId, Long passkeyId);
}
