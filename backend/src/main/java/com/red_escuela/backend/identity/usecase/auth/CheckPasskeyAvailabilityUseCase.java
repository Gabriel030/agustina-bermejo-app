package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.PasskeyAvailabilityResponse;

public interface CheckPasskeyAvailabilityUseCase {
    PasskeyAvailabilityResponse checkAvailability();
}
