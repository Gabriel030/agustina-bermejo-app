package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackFailureCode;
import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import com.red_escuela.backend.feedback.repository.FeedbackAttachmentRepository;
import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class FeedbackDeliveryMetrics {

    static final String PENDING_METER = "feedback.attachment.upload.pending";
    static final String OLDEST_METER = "feedback.attachment.upload.oldest.seconds";
    static final String REJECTED_METER = "feedback.submission.rejected";
    static final String EXPIRED_METER = "feedback.submission.expired";

    private final FeedbackSubmissionRepository feedbackSubmissionRepository;
    private final FeedbackAttachmentRepository feedbackAttachmentRepository;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    public FeedbackDeliveryMetrics(FeedbackSubmissionRepository feedbackSubmissionRepository, FeedbackAttachmentRepository feedbackAttachmentRepository,
                                   MeterRegistry meterRegistry, Clock clock) {
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
        this.feedbackAttachmentRepository = feedbackAttachmentRepository;
        this.meterRegistry = meterRegistry;
        this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void registerMeters() {
        Gauge.builder(PENDING_METER, this::pendingImages).register(meterRegistry);
        Gauge.builder(OLDEST_METER, this::oldestPendingImageSeconds).register(meterRegistry);
        for (RejectionReason reason : RejectionReason.values()) {
            rejectedCounter(reason);
        }
        expiredCounter();
    }

    public void countRejectedSubmission(FeedbackFailureCode failureCode) {
        rejectedCounter(RejectionReason.of(failureCode)).increment();
    }

    public void countExpiredSubmissions(int expired) {
        if (expired > 0) {
            expiredCounter().increment(expired);
        }
    }

    double pendingImages() {
        return feedbackAttachmentRepository.countPendingImagesOfSubmissionsWithStatus(FeedbackStatus.PENDING);
    }

    double oldestPendingImageSeconds() {
        Instant now = clock.instant();
        return feedbackSubmissionRepository.findOldestCreatedAtWithPendingImageByStatus(FeedbackStatus.PENDING)
                .map(oldest -> Math.max(Duration.between(oldest, now).toSeconds(), 0L))
                .orElse(0L);
    }

    private Counter rejectedCounter(RejectionReason reason) {
        return Counter.builder(REJECTED_METER).tag("reason", reason.tagValue()).register(meterRegistry);
    }

    private Counter expiredCounter() {
        return Counter.builder(EXPIRED_METER).register(meterRegistry);
    }

    enum RejectionReason {
        MESSAGE,
        ATTACHMENT;

        static RejectionReason of(FeedbackFailureCode failureCode) {
            return failureCode == FeedbackFailureCode.MESSAGE_REJECTED ? MESSAGE : ATTACHMENT;
        }

        String tagValue() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
