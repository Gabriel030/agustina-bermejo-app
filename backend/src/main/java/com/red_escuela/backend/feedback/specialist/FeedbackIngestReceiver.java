package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.ExpectedFeedbackAttachment;
import com.red_escuela.backend.feedback.domain.FeedbackIngest;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import com.red_escuela.backend.platform.model.MessageRejectedException;
import com.red_escuela.backend.platform.model.MessageRejectionReason;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class FeedbackIngestReceiver {

    private static final Duration INGEST_WINDOW = Duration.ofHours(1);

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final int ingestCapacityPerInstitute;

    public FeedbackIngestReceiver(PlatformFeedbackRepository platformFeedbackRepository, ObjectMapper objectMapper, Clock clock,
                                  @Value("${app.rate-limit.feedback-ingest.capacity:60}") int ingestCapacityPerInstitute) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.ingestCapacityPerInstitute = ingestCapacityPerInstitute;
    }

    @Transactional
    public void receiveOnce(Long instituteId, UUID messageId, FeedbackIngest ingest) {
        if (platformFeedbackRepository.existsByInstituteIdAndExternalId(instituteId, messageId)) {
            return;
        }
        Instant now = clock.instant();
        requireRoomUnderIngestLimit(instituteId, now);
        platformFeedbackRepository.save(platformFeedbackOf(instituteId, messageId, ingest, now));
    }

    private void requireRoomUnderIngestLimit(Long instituteId, Instant now) {
        long receivedInWindow = platformFeedbackRepository.countByInstituteIdAndReceivedAtGreaterThanEqual(instituteId, now.minus(INGEST_WINDOW));
        if (receivedInWindow >= ingestCapacityPerInstitute) {
            throw new MessageRejectedException(MessageRejectionReason.TOO_LARGE);
        }
    }

    private PlatformFeedback platformFeedbackOf(Long instituteId, UUID messageId, FeedbackIngest ingest, Instant now) {
        return PlatformFeedback.builder()
                .instituteId(instituteId)
                .externalId(messageId)
                .activeRole(ingest.activeRole())
                .reporterName(ingest.reporterName())
                .reporterEmail(ingest.reporterEmail())
                .title(ingest.title())
                .detail(ingest.detail())
                .aboutScreen(ingest.aboutScreen())
                .screenPattern(ingest.screenPattern())
                .screenName(ingest.screenName())
                .clientContext(ingest.clientContextJson())
                .recentErrors(ingest.recentErrorsJson())
                .expectedAttachments(expectedAttachmentsJson(ingest.attachments()))
                .appVersion(ingest.appVersion())
                .backendVersion(ingest.backendVersion())
                .submittedAt(ingest.submittedAt())
                .receivedAt(now)
                .build();
    }

    private String expectedAttachmentsJson(List<ExpectedFeedbackAttachment> attachments) {
        return objectMapper.writeValueAsString(attachments);
    }
}
