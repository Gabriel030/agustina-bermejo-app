package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.domain.ReceiveFeedbackAttachmentCommand;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentRequestInvalidException;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTypeUnsupportedException;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class FeedbackAttachmentRequestPolicy {

    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");
    private static final Pattern SHA256 = Pattern.compile("^[0-9a-f]{64}$");

    private FeedbackAttachmentRequestPolicy() {
    }

    public static ReceiveFeedbackAttachmentCommand requireValidShape(ReceiveFeedbackAttachmentCommand command) {
        boolean validPosition = command.position() >= 1 && command.position() <= FeedbackSubmissionPolicy.MAX_IMAGES;
        String declaredSha256 = command.declaredSha256() == null ? "" : command.declaredSha256().strip().toLowerCase(Locale.ROOT);
        boolean validDigest = SHA256.matcher(declaredSha256).matches();
        boolean hasContent = command.content() != null && command.content().length > 0;
        if (!validPosition || !validDigest || !hasContent) {
            throw new FeedbackAttachmentRequestInvalidException();
        }
        String contentType = mediaTypeEssenceOf(command.contentType());
        if (!IMAGE_TYPES.contains(contentType)) {
            throw new FeedbackAttachmentTypeUnsupportedException();
        }
        return new ReceiveFeedbackAttachmentCommand(command.credential(), command.messageId(), command.position(), contentType, declaredSha256, command.content());
    }

    private static String mediaTypeEssenceOf(String contentType) {
        if (contentType == null) {
            return "";
        }
        int parametersStart = contentType.indexOf(';');
        String essence = parametersStart < 0 ? contentType : contentType.substring(0, parametersStart);
        return essence.strip().toLowerCase(Locale.ROOT);
    }
}
