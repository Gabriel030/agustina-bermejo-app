package com.red_escuela.backend.identity.usecase.passkey;

import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsCommand;
import com.red_escuela.backend.identity.dto.PasskeyRegistrationOptionsResponse;

public interface StartPasskeyRegistrationUseCase {
    PasskeyRegistrationOptionsResponse startRegistration(PasskeyRegistrationOptionsCommand command);
}
