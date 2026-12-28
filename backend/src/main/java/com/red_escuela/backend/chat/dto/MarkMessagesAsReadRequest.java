package com.red_escuela.backend.chat.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record MarkMessagesAsReadRequest(@NotNull @PositiveOrZero Long upToNumber) {
}
