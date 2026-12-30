package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.model.InboundMessage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record InstituteMessagesRequest(@NotNull @Size(max = 20) List<@Valid @NotNull InboundMessageRequest> messages) {

    public List<InboundMessage> toDomain() {
        return messages.stream().map(InboundMessageRequest::toDomain).toList();
    }
}
