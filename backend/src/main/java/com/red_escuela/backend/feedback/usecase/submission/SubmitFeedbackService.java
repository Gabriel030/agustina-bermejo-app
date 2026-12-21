package com.red_escuela.backend.feedback.usecase.submission;

import com.red_escuela.backend.feedback.domain.FeedbackDraft;
import com.red_escuela.backend.feedback.domain.FeedbackSubmissionReceipt;
import com.red_escuela.backend.feedback.domain.FeedbackSubmitter;
import com.red_escuela.backend.feedback.policy.FeedbackSubmissionPolicy;
import com.red_escuela.backend.feedback.service.StoreFeedbackSubmissionTransaction;
import com.red_escuela.backend.feedback.specialist.FeedbackSettings;
import com.red_escuela.backend.feedback.specialist.FeedbackSubmitterResolver;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@UseCase
public class SubmitFeedbackService implements SubmitFeedbackUseCase {

    private final FeedbackSettings feedbackSettings;
    private final FeedbackSubmitterResolver feedbackSubmitterResolver;
    private final StoreFeedbackSubmissionTransaction storeFeedbackSubmissionTransaction;

    public SubmitFeedbackService(FeedbackSettings feedbackSettings, FeedbackSubmitterResolver feedbackSubmitterResolver,
                                 StoreFeedbackSubmissionTransaction storeFeedbackSubmissionTransaction) {
        this.feedbackSettings = feedbackSettings;
        this.feedbackSubmitterResolver = feedbackSubmitterResolver;
        this.storeFeedbackSubmissionTransaction = storeFeedbackSubmissionTransaction;
    }

    @Override
    public FeedbackSubmissionReceipt submitFeedback(SubmitFeedbackCommand command) {
        feedbackSettings.requireEnabled();
        FeedbackSubmitter submitter = feedbackSubmitterResolver.resolveCurrentSubmitter();
        List<MultipartFile> images = command.images();
        List<Long> imageSizes = images.stream().map(MultipartFile::getSize).toList();
        FeedbackDraft draft = FeedbackSubmissionPolicy.requireValidDraft(command.request(), submitter, imageSizes);
        return storeFeedbackSubmissionTransaction.storeSubmission(submitter.personId(), draft, images);
    }
}
