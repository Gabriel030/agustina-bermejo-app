package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.model.InboundMessage;
import com.red_escuela.backend.platform.model.MessageRejectedException;
import com.red_escuela.backend.platform.model.MessageRejectionReason;
import com.red_escuela.backend.platform.api.PlatformMessageHandler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InboundMessageValidator {

    public static final int MAX_PAYLOAD_BYTES = 64 * 1024;

    private final PlatformMessageTypeRegistry typeRegistry;

    public InboundMessageValidator(PlatformMessageTypeRegistry typeRegistry) {
        this.typeRegistry = typeRegistry;
    }

    public JsonNode validatedPayloadOf(Long instituteId, InboundMessage message) {
        PlatformMessageHandler handler = typeRegistry.handlerFor(message.type())
                .orElseThrow(() -> new MessageRejectedException(MessageRejectionReason.UNKNOWN_TYPE));
        int payloadBytes = message.payload().toString().getBytes(StandardCharsets.UTF_8).length;
        if (payloadBytes > MAX_PAYLOAD_BYTES) {
            throw new MessageRejectedException(MessageRejectionReason.TOO_LARGE);
        }
        return handler.accept(instituteId, message);
    }
}
