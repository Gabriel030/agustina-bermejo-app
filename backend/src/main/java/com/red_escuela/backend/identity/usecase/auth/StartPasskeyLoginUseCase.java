package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.PasskeyLoginOptionsResponse;

public interface StartPasskeyLoginUseCase {
    PasskeyLoginOptionsResponse startLogin(String ipAddress);
}
