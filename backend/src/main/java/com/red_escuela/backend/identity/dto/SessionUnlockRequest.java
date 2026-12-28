package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record SessionUnlockRequest(@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 200) String password, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 4096) String idToken,
                                   @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 200) String challengeId, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Map<String, Object> credential) {
}
