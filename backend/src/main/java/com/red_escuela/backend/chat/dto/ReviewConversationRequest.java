package com.red_escuela.backend.chat.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ReviewConversationRequest(@NotNull String reason, @PositiveOrZero Long afterNumber, Integer limit) {
}
