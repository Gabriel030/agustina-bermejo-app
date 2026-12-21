package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.dto.PasskeyLoginCommand;

public interface FinishPasskeyLoginUseCase {
    AuthTokens finishLogin(PasskeyLoginCommand command);
}
