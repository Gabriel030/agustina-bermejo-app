package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackIngest;
import com.red_escuela.backend.feedback.policy.FeedbackIngestPolicy;
import com.red_escuela.backend.platform.api.PlatformMessageHandler;
import com.red_escuela.backend.platform.model.InboundMessage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class FeedbackMessageHandler extends PlatformMessageHandler {

    private final FeedbackIngestReceiver feedbackIngestReceiver;
    private final ObjectMapper objectMapper;

    public FeedbackMessageHandler(FeedbackIngestReceiver feedbackIngestReceiver, ObjectMapper objectMapper) {
        this.feedbackIngestReceiver = feedbackIngestReceiver;
        this.objectMapper = objectMapper;
    }

    @Override
    public String type() {
        return FeedbackMessageEnqueuer.MESSAGE_TYPE;
    }

    @Override
    public JsonNode accept(InboundMessage message) {
        throw new IllegalStateException("El feedback necesita el instituto de la credencial: usar accept(instituteId, message)");
    }

    @Override
    public JsonNode accept(Long instituteId, InboundMessage message) {
        FeedbackIngest ingest = FeedbackIngestPolicy.requireValidIngest(message.payload());
        feedbackIngestReceiver.receiveOnce(instituteId, message.messageId(), ingest);
        return objectMapper.createObjectNode().put("movedTo", "platform_feedback");
    }
}
