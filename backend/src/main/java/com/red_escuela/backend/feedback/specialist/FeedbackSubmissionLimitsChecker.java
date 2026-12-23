package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import com.red_escuela.backend.feedback.exception.FeedbackBacklogFullException;
import com.red_escuela.backend.feedback.exception.FeedbackRateLimitedException;
import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Component
public class FeedbackSubmissionLimitsChecker {
    private static final Duration DAILY_WINDOW = Duration.ofHours(24);

    private final FeedbackSubmissionRepository feedbackSubmissionRepository;
    private final FeedbackSettings feedbackSettings;
    private final Clock clock;

    public FeedbackSubmissionLimitsChecker(FeedbackSubmissionRepository feedbackSubmissionRepository, FeedbackSettings feedbackSettings, Clock clock) {
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
        this.feedbackSettings = feedbackSettings;
        this.clock = clock;
    }

    public void requireRoomForNewSubmissionOf(Long personId) {
        requireDailyLimitNotReached(personId);
        requireBacklogNotFull(personId);
    }

    private void requireDailyLimitNotReached(Long personId) {
        Instant now = clock.instant();
        Instant windowStart = now.minus(DAILY_WINDOW);
        long sentInWindow = feedbackSubmissionRepository.countBySubmittedByPersonIdAndCreatedAtGreaterThanEqual(personId, windowStart);
        if (sentInWindow < feedbackSettings.getDailyLimit()) {
            return;
        }
        Optional<FeedbackSubmission> oldestInWindow = feedbackSubmissionRepository
                .findFirstBySubmittedByPersonIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAsc(personId, windowStart);
        Duration retryAfter = oldestInWindow
                .map(oldest -> Duration.between(now, oldest.getCreatedAt().plus(DAILY_WINDOW)))
                .filter(wait -> !wait.isNegative() && !wait.isZero())
                .orElse(Duration.ofHours(1));
        throw FeedbackRateLimitedException.retryAfter(retryAfter);
    }

    private void requireBacklogNotFull(Long personId) {
        long pendingOfPerson = feedbackSubmissionRepository.countBySubmittedByPersonIdAndStatus(personId, FeedbackStatus.PENDING);
        long pendingOfInstallation = feedbackSubmissionRepository.countByStatus(FeedbackStatus.PENDING);
        if (pendingOfPerson >= feedbackSettings.getPendingPerPersonLimit() || pendingOfInstallation >= feedbackSettings.getPendingGlobalLimit()) {
            throw new FeedbackBacklogFullException();
        }
    }
}
