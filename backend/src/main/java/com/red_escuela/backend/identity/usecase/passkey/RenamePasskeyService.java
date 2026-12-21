package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyItemResponse;
import com.red_escuela.backend.identity.service.PasskeyRenameTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RenamePasskeyService implements RenamePasskeyUseCase {
    private final PasskeyRenameTransaction passkeyRenameTransaction;

    public RenamePasskeyService(PasskeyRenameTransaction passkeyRenameTransaction) {
        this.passkeyRenameTransaction = passkeyRenameTransaction;
    }

    @Override
    public PasskeyItemResponse renamePasskey(Long personId, Long passkeyId, String deviceName) {
        return passkeyRenameTransaction.rename(personId, passkeyId, deviceName);
    }
}
