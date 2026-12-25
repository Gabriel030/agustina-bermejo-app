package com.red_escuela.backend.chat.dto;

import jakarta.validation.constraints.NotNull;

public record StartConversationRequest(@NotNull Long participantPersonId) {
}
