package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.service.PasskeyRemovalTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RemovePasskeyService implements RemovePasskeyUseCase {
    private final PasskeyRemovalTransaction passkeyRemovalTransaction;

    public RemovePasskeyService(PasskeyRemovalTransaction passkeyRemovalTransaction) {
        this.passkeyRemovalTransaction = passkeyRemovalTransaction;
    }

    @Override
    public void removePasskey(Long personId, Long passkeyId) {
        passkeyRemovalTransaction.remove(personId, passkeyId);
    }
}
