package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyListResponse;

public interface ListOwnPasskeysUseCase {
    PasskeyListResponse listPasskeys(Long personId);
}
