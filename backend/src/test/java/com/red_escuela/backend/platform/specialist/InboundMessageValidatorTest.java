package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.model.InboundMessage;
import com.red_escuela.backend.platform.model.MessageRejectedException;
import com.red_escuela.backend.platform.model.MessageRejectionReason;
import com.red_escuela.backend.platform.api.PlatformMessageHandler;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InboundMessageValidatorTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final PlatformMessageHandler acceptingOnlyTexts = new PlatformMessageHandler() {
        @Override
        public String type() {
            return "FEEDBACK";
        }

        @Override
        public JsonNode accept(InboundMessage message) {
            if (!message.payload().has("text")) {
                throw new MessageRejectedException(MessageRejectionReason.INVALID_SCHEMA);
            }
            return MAPPER.createObjectNode().put("text", message.payload().get("text").asString());
        }
    };

    private static final Long INSTITUTE_ID = 7L;

    private final InboundMessageValidator validator = new InboundMessageValidator(new PlatformMessageTypeRegistry(List.of(acceptingOnlyTexts)));

    private static InboundMessage messageOf(String type, JsonNode payload) {
        return new InboundMessage(UUID.randomUUID(), type, 1, LocalDateTime.parse("2026-12-21T10:00:00"), payload);
    }

    private static JsonNode payloadWithTextOfBytes(int bytes) {
        return MAPPER.createObjectNode().put("text", "a".repeat(bytes - "{\"text\":\"\"}".length()));
    }

    @Test
    void handlerOutputIsWhatGetsKept() {
        JsonNode sent = MAPPER.createObjectNode().put("text", "hola").put("extra", "descartado");

        JsonNode kept = validator.validatedPayloadOf(INSTITUTE_ID, messageOf("FEEDBACK", sent));

        assertThat(kept.has("extra")).isFalse();
        assertThat(kept.get("text").asString()).isEqualTo("hola");
    }

    @Test
    void unregisteredTypeIsRejectedAsUnknown() {
        assertThatThrownBy(() -> validator.validatedPayloadOf(INSTITUTE_ID, messageOf("NEW_TYPE", payloadWithTextOfBytes(50))))
                .isInstanceOfSatisfying(MessageRejectedException.class, rejection -> assertThat(rejection.reason()).isEqualTo(MessageRejectionReason.UNKNOWN_TYPE));
    }

    @Test
    void payloadOverSixtyFourKilobytesIsRejectedAsTooLarge() {
        assertThatThrownBy(() -> validator.validatedPayloadOf(INSTITUTE_ID, messageOf("FEEDBACK", payloadWithTextOfBytes(64 * 1024 + 1))))
                .isInstanceOfSatisfying(MessageRejectedException.class, rejection -> assertThat(rejection.reason()).isEqualTo(MessageRejectionReason.TOO_LARGE));
    }

    @Test
    void payloadExactlyAtSixtyFourKilobytesIsAccepted() {
        JsonNode kept = validator.validatedPayloadOf(INSTITUTE_ID, messageOf("FEEDBACK", payloadWithTextOfBytes(64 * 1024)));

        assertThat(kept.has("text")).isTrue();
    }

    @Test
    void handlerRejectionPropagatesItsReason() {
        assertThatThrownBy(() -> validator.validatedPayloadOf(INSTITUTE_ID, messageOf("FEEDBACK", MAPPER.createObjectNode())))
                .isInstanceOfSatisfying(MessageRejectedException.class, rejection -> assertThat(rejection.reason()).isEqualTo(MessageRejectionReason.INVALID_SCHEMA));
    }

    @Test
    void handlerReceivesTheInstituteIdOfTheCredential() {
        AtomicReference<Long> received = new AtomicReference<>();
        PlatformMessageHandler instituteAware = new PlatformMessageHandler() {
            @Override
            public String type() {
                return "FEEDBACK";
            }

            @Override
            public JsonNode accept(InboundMessage message) {
                return message.payload();
            }

            @Override
            public JsonNode accept(Long instituteId, InboundMessage message) {
                received.set(instituteId);
                return message.payload();
            }
        };
        InboundMessageValidator instituteAwareValidator = new InboundMessageValidator(new PlatformMessageTypeRegistry(List.of(instituteAware)));

        instituteAwareValidator.validatedPayloadOf(INSTITUTE_ID, messageOf("FEEDBACK", MAPPER.createObjectNode().put("text", "hola")));

        assertThat(received.get()).isEqualTo(INSTITUTE_ID);
    }
}
