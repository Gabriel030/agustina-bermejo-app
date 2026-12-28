package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackInbox;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackQuery;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackSort;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackInboxReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class ListPlatformFeedbackService implements ListPlatformFeedbackUseCase {

    private final PlatformFeedbackInboxReader platformFeedbackInboxReader;

    public ListPlatformFeedbackService(PlatformFeedbackInboxReader platformFeedbackInboxReader) {
        this.platformFeedbackInboxReader = platformFeedbackInboxReader;
    }

    @Override
    public PlatformFeedbackInbox listPlatformFeedback(ListPlatformFeedbackCommand command) {
        int boundedPage = Math.max(command.page(), 0);
        int boundedSize = Math.min(Math.max(command.size(), 1), PageResponse.MAX_SIZE);
        PlatformFeedbackSort sort = PlatformFeedbackSort.parse(command.sort());
        return platformFeedbackInboxReader.readInbox(new PlatformFeedbackQuery(command.filter(), sort, boundedPage, boundedSize));
    }
}
