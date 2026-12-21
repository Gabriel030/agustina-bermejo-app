package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record UpdateUiStateRequest(@NotNull Map<String, Object> value) {
}
