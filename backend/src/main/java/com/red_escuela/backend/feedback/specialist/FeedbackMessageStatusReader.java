package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.platform.api.PlatformOutbox;
import com.red_escuela.backend.platform.model.OutboxStatus;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class FeedbackMessageStatusReader {

    private final PlatformOutbox platformOutbox;

    public FeedbackMessageStatusReader(PlatformOutbox platformOutbox) {
        this.platformOutbox = platformOutbox;
    }

    public Optional<OutboxStatus> statusOf(UUID messageId) {
        return platformOutbox.statusOf(messageId);
    }
}
