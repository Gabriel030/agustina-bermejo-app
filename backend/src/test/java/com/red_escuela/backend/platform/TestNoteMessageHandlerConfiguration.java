package com.red_escuela.backend.platform;

import com.red_escuela.backend.platform.model.InboundMessage;
import com.red_escuela.backend.platform.model.MessageRejectedException;
import com.red_escuela.backend.platform.model.MessageRejectionReason;
import com.red_escuela.backend.platform.api.PlatformMessageHandler;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@TestConfiguration
public class TestNoteMessageHandlerConfiguration {

    public static final String TYPE = "TEST_NOTE";

    @Bean
    PlatformMessageHandler testNoteMessageHandler() {
        return new PlatformMessageHandler() {
            @Override
            public String type() {
                return TYPE;
            }

            @Override
            public JsonNode accept(InboundMessage message) {
                JsonNode text = message.payload().get("text");
                if (text == null || !text.isString()) {
                    throw new MessageRejectedException(MessageRejectionReason.INVALID_SCHEMA);
                }
                return JsonMapper.builder().build().createObjectNode().put("text", text.asString());
            }
        };
    }
}
