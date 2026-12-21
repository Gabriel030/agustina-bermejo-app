package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyItemResponse;

public interface RenamePasskeyUseCase {
    PasskeyItemResponse renamePasskey(Long personId, Long passkeyId, String deviceName);
}
