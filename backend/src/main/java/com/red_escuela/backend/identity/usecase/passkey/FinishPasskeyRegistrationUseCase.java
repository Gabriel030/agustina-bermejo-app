package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyItemResponse;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationCommand;

public interface FinishPasskeyRegistrationUseCase {
    PasskeyItemResponse finishRegistration(PasskeyRegistrationCommand command);
}
