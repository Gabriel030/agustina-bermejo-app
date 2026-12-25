package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.model.InboundMessage;
import com.red_escuela.backend.platform.api.PlatformMessageHandler;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlatformMessageTypeRegistryTest {

    private static PlatformMessageHandler handlerOf(String type) {
        return new PlatformMessageHandler() {
            @Override
            public String type() {
                return type;
            }

            @Override
            public JsonNode accept(InboundMessage message) {
                return message.payload();
            }
        };
    }

    @Test
    void registeredTypeResolvesToItsHandler() {
        PlatformMessageHandler feedback = handlerOf("FEEDBACK");
        PlatformMessageTypeRegistry registry = new PlatformMessageTypeRegistry(List.of(feedback, handlerOf("OTHER")));

        assertThat(registry.handlerFor("FEEDBACK")).containsSame(feedback);
    }

    @Test
    void unregisteredTypeResolvesToNothing() {
        PlatformMessageTypeRegistry registry = new PlatformMessageTypeRegistry(List.of(handlerOf("FEEDBACK")));

        assertThat(registry.handlerFor("UNKNOWN")).isEmpty();
    }

    @Test
    void registryWithoutHandlersKnowsNoType() {
        assertThat(new PlatformMessageTypeRegistry(List.of()).handlerFor("FEEDBACK")).isEmpty();
    }

    @Test
    void twoHandlersForTheSameTypeFailAtStartup() {
        assertThatThrownBy(() -> new PlatformMessageTypeRegistry(List.of(handlerOf("FEEDBACK"), handlerOf("FEEDBACK"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("FEEDBACK");
    }
}
