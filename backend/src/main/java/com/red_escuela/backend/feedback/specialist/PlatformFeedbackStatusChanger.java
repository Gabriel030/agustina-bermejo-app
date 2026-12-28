package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatusChange;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackEntryNotFoundException;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackStatusTransitionInvalidException;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackStatusChanger {

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder;
    private final Clock clock;

    public PlatformFeedbackStatusChanger(PlatformFeedbackRepository platformFeedbackRepository, PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder,
                                         Clock clock) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.platformFeedbackAuditRecorder = platformFeedbackAuditRecorder;
        this.clock = clock;
    }

    @Transactional
    public PlatformFeedbackStatusChange changeStatus(UUID feedbackId, PlatformFeedbackStatus target) {
        PlatformFeedback feedback = platformFeedbackRepository.findByIdForUpdate(feedbackId).orElseThrow(PlatformFeedbackEntryNotFoundException::new);
        PlatformFeedbackStatus current = feedback.getStatus();
        if (!current.canMoveTo(target)) {
            throw PlatformFeedbackStatusTransitionInvalidException.between(current, target);
        }
        feedback.setStatus(target);
        feedback.setStatusChangedAt(Instant.now(clock));
        platformFeedbackAuditRecorder.recordStatusChange(feedbackId, current, target);
        return new PlatformFeedbackStatusChange(feedbackId, target, feedback.getStatusChangedAt());
    }
}
