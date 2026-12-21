package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.PasskeyAvailabilityResponse;
import com.red_escuela.backend.identity.usecase.auth.CheckPasskeyAvailabilityUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PasskeyController {
    private final CheckPasskeyAvailabilityUseCase checkPasskeyAvailabilityUseCase;

    public PasskeyController(CheckPasskeyAvailabilityUseCase checkPasskeyAvailabilityUseCase) {
        this.checkPasskeyAvailabilityUseCase = checkPasskeyAvailabilityUseCase;
    }

    @GetMapping("/auth/passkey/availability")
    public PasskeyAvailabilityResponse availability() {
        return checkPasskeyAvailabilityUseCase.checkAvailability();
    }
}
