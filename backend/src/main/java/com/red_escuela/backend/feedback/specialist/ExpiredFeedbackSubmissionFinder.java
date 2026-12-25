package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class ExpiredFeedbackSubmissionFinder {

    private final FeedbackSubmissionRepository feedbackSubmissionRepository;

    public ExpiredFeedbackSubmissionFinder(FeedbackSubmissionRepository feedbackSubmissionRepository) {
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
    }

    public List<UUID> findIdsToPurge(Instant cutoff, int limit) {
        return feedbackSubmissionRepository.findIdsToPurgeUpTo(cutoff, PageRequest.ofSize(limit));
    }
}
