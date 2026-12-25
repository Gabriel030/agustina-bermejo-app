package com.red_escuela.backend.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendChatMessageRequest(@NotBlank @Size(max = 64) String clientKey, @NotBlank @Size(max = 4000) String body) {
}
