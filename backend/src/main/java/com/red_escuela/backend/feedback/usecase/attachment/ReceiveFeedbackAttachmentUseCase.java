package com.red_escuela.backend.feedback.usecase.attachment;

import com.red_escuela.backend.feedback.domain.FeedbackAttachmentReceipt;
import com.red_escuela.backend.feedback.domain.ReceiveFeedbackAttachmentCommand;

public interface ReceiveFeedbackAttachmentUseCase {

    FeedbackAttachmentReceipt receiveFeedbackAttachment(ReceiveFeedbackAttachmentCommand command);
}
