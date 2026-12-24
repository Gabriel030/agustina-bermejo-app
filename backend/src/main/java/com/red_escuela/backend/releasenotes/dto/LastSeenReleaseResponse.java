package com.red_escuela.backend.releasenotes.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Optional;

public record LastSeenReleaseResponse(@Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) Integer lastSeenRelease) {

    public static LastSeenReleaseResponse of(Optional<Integer> lastSeenRelease) {
        return new LastSeenReleaseResponse(lastSeenRelease.orElse(null));
    }
}
