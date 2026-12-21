package com.red_escuela.backend.identity.dto;

import java.time.Instant;
import java.util.Map;

public record UiStateResponse(String key, Map<String, Object> value, Instant updatedAt) {
}
