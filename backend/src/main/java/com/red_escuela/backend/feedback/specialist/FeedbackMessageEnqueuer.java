package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackDraft;
import com.red_escuela.backend.feedback.domain.FeedbackSubmitter;
import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import com.red_escuela.backend.platform.api.PlatformOutbox;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class FeedbackMessageEnqueuer {

    public static final String MESSAGE_TYPE = "FEEDBACK";
    public static final int SCHEMA_VERSION = 1;

    private final ObjectProvider<PlatformOutbox> platformOutbox;
    private final FeedbackPayloadMapper feedbackPayloadMapper;

    public FeedbackMessageEnqueuer(ObjectProvider<PlatformOutbox> platformOutbox, FeedbackPayloadMapper feedbackPayloadMapper) {
        this.platformOutbox = platformOutbox;
        this.feedbackPayloadMapper = feedbackPayloadMapper;
    }

    public Optional<UUID> enqueueFeedbackMessage(FeedbackDraft draft, FeedbackSubmitter submitter, Instant submittedAt, List<FeedbackAttachment> attachments) {
        PlatformOutbox outbox = platformOutbox.getIfAvailable();
        if (outbox == null) {
            return Optional.empty();
        }
        JsonNode payload = feedbackPayloadMapper.toPayload(draft, submitter, submittedAt, attachments);
        return Optional.of(outbox.enqueue(MESSAGE_TYPE, SCHEMA_VERSION, payload));
    }
}
