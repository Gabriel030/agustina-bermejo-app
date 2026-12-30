package com.red_escuela.backend.feedback.service;

import com.red_escuela.backend.feedback.domain.FeedbackDraft;
import com.red_escuela.backend.feedback.domain.FeedbackSubmissionReceipt;
import com.red_escuela.backend.feedback.domain.FeedbackSubmitter;
import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import com.red_escuela.backend.feedback.specialist.FeedbackAttachmentStorer;
import com.red_escuela.backend.feedback.specialist.FeedbackDuplicateFinder;
import com.red_escuela.backend.feedback.specialist.FeedbackMessageEnqueuer;
import com.red_escuela.backend.feedback.specialist.FeedbackSubmissionLimitsChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class StoreFeedbackSubmissionTransaction {

    private final FeedbackDuplicateFinder feedbackDuplicateFinder;
    private final FeedbackSubmissionLimitsChecker feedbackSubmissionLimitsChecker;
    private final FeedbackSubmissionRepository feedbackSubmissionRepository;
    private final FeedbackAttachmentStorer feedbackAttachmentStorer;
    private final FeedbackMessageEnqueuer feedbackMessageEnqueuer;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public StoreFeedbackSubmissionTransaction(FeedbackDuplicateFinder feedbackDuplicateFinder,
                                              FeedbackSubmissionLimitsChecker feedbackSubmissionLimitsChecker,
                                              FeedbackSubmissionRepository feedbackSubmissionRepository,
                                              FeedbackAttachmentStorer feedbackAttachmentStorer, FeedbackMessageEnqueuer feedbackMessageEnqueuer,
                                              ObjectMapper objectMapper, Clock clock) {
        this.feedbackMessageEnqueuer = feedbackMessageEnqueuer;
        this.feedbackDuplicateFinder = feedbackDuplicateFinder;
        this.feedbackSubmissionLimitsChecker = feedbackSubmissionLimitsChecker;
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
        this.feedbackAttachmentStorer = feedbackAttachmentStorer;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional
    public FeedbackSubmissionReceipt storeSubmission(FeedbackSubmitter submitter, FeedbackDraft draft, List<MultipartFile> images) {
        Long personId = submitter.personId();
        Optional<FeedbackSubmission> identicalSubmission = feedbackDuplicateFinder.findIdenticalSubmissionOf(personId, draft);
        if (identicalSubmission.isPresent()) {
            FeedbackSubmission existing = identicalSubmission.get();
            return FeedbackSubmissionReceipt.existing(existing.getId(), existing.getStatus());
        }
        feedbackSubmissionLimitsChecker.requireRoomForNewSubmissionOf(personId);
        FeedbackSubmission submission = feedbackSubmissionRepository.save(newSubmissionOf(personId, draft));
        List<FeedbackAttachment> attachments = feedbackAttachmentStorer.storeImagesOf(submission.getId(), images);
        feedbackMessageEnqueuer.enqueueFeedbackMessage(draft, submitter, submission.getCreatedAt(), attachments).ifPresent(submission::setOutboxMessageId);
        return FeedbackSubmissionReceipt.created(submission.getId(), submission.getStatus());
    }

    private FeedbackSubmission newSubmissionOf(Long personId, FeedbackDraft draft) {
        Instant now = clock.instant();
        return FeedbackSubmission.builder()
                .submittedByPersonId(personId)
                .activeRole(draft.activeRole())
                .title(draft.title())
                .detail(draft.detail())
                .aboutScreen(draft.aboutScreen())
                .screenPattern(draft.screenPattern())
                .screenName(draft.screenName())
                .clientContext(objectMapper.writeValueAsString(draft.clientContext()))
                .recentErrors(objectMapper.writeValueAsString(draft.recentErrors()))
                .nextAttemptAt(now)
                .createdAt(now)
                .build();
    }
}
