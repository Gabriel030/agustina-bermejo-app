package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.GoogleRegisterRequest;
import com.red_escuela.backend.identity.dto.AuthTokens;

public interface RegisterWithGoogleUseCase {
    AuthTokens register(GoogleRegisterRequest request);
}
