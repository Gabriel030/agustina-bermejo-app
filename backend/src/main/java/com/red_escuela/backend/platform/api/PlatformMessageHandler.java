package com.red_escuela.backend.platform.api;

import com.red_escuela.backend.platform.model.InboundMessage;
import tools.jackson.databind.JsonNode;

public abstract class PlatformMessageHandler {

    public abstract String type();

    public abstract JsonNode accept(InboundMessage message);

    public JsonNode accept(Long instituteId, InboundMessage message) {
        return accept(message);
    }
}
