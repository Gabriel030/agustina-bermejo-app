package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyListResponse;
import com.red_escuela.backend.identity.service.OwnPasskeysReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListOwnPasskeysService implements ListOwnPasskeysUseCase {
    private final OwnPasskeysReader ownPasskeysReader;

    public ListOwnPasskeysService(OwnPasskeysReader ownPasskeysReader) {
        this.ownPasskeysReader = ownPasskeysReader;
    }

    @Override
    public PasskeyListResponse listPasskeys(Long personId) {
        return ownPasskeysReader.read(personId);
    }
}
