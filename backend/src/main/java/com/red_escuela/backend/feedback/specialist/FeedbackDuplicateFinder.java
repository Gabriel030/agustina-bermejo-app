package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackDraft;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

@Component
public class FeedbackDuplicateFinder {
    private static final Duration DUPLICATE_WINDOW = Duration.ofHours(24);

    private final FeedbackSubmissionRepository feedbackSubmissionRepository;
    private final Clock clock;

    public FeedbackDuplicateFinder(FeedbackSubmissionRepository feedbackSubmissionRepository, Clock clock) {
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
        this.clock = clock;
    }

    public Optional<FeedbackSubmission> findIdenticalSubmissionOf(Long personId, FeedbackDraft draft) {
        return feedbackSubmissionRepository.findFirstBySubmittedByPersonIdAndTitleAndDetailAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(
                personId, draft.title(), draft.detail(), clock.instant().minus(DUPLICATE_WINDOW));
    }
}
