package com.red_escuela.backend.feedback.usecase.attachment;

import com.red_escuela.backend.feedback.domain.FeedbackAttachmentReceipt;
import com.red_escuela.backend.feedback.domain.ReceiveFeedbackAttachmentCommand;
import com.red_escuela.backend.feedback.policy.FeedbackAttachmentRequestPolicy;
import com.red_escuela.backend.feedback.specialist.FeedbackInstituteAuthenticator;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackAttachmentReceiver;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class ReceiveFeedbackAttachmentService implements ReceiveFeedbackAttachmentUseCase {

    private final FeedbackInstituteAuthenticator feedbackInstituteAuthenticator;
    private final PlatformFeedbackAttachmentReceiver platformFeedbackAttachmentReceiver;

    public ReceiveFeedbackAttachmentService(FeedbackInstituteAuthenticator feedbackInstituteAuthenticator,
                                            PlatformFeedbackAttachmentReceiver platformFeedbackAttachmentReceiver) {
        this.feedbackInstituteAuthenticator = feedbackInstituteAuthenticator;
        this.platformFeedbackAttachmentReceiver = platformFeedbackAttachmentReceiver;
    }

    @Override
    public FeedbackAttachmentReceipt receiveFeedbackAttachment(ReceiveFeedbackAttachmentCommand command) {
        Long instituteId = feedbackInstituteAuthenticator.requireInstituteIdOf(command.credential());
        ReceiveFeedbackAttachmentCommand validCommand = FeedbackAttachmentRequestPolicy.requireValidShape(command);
        return platformFeedbackAttachmentReceiver.receiveOnce(instituteId, validCommand);
    }
}
