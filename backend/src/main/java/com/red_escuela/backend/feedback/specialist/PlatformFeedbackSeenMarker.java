package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackSeenMarker {

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder;
    private final Clock clock;

    public PlatformFeedbackSeenMarker(PlatformFeedbackRepository platformFeedbackRepository, PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder,
                                      Clock clock) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.platformFeedbackAuditRecorder = platformFeedbackAuditRecorder;
        this.clock = clock;
    }

    @Transactional
    public void markSeenWhenNew(UUID feedbackId) {
        int updated = platformFeedbackRepository.markSeenWhenNew(feedbackId, Instant.now(clock));
        if (updated > 0) {
            platformFeedbackAuditRecorder.recordStatusChange(feedbackId, PlatformFeedbackStatus.NEW, PlatformFeedbackStatus.SEEN);
        }
    }
}
