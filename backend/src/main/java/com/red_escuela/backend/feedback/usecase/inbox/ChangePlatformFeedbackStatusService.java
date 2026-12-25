package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatusChange;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackRequestInvalidException;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackStatusChanger;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class ChangePlatformFeedbackStatusService implements ChangePlatformFeedbackStatusUseCase {

    private final PlatformFeedbackStatusChanger platformFeedbackStatusChanger;

    public ChangePlatformFeedbackStatusService(PlatformFeedbackStatusChanger platformFeedbackStatusChanger) {
        this.platformFeedbackStatusChanger = platformFeedbackStatusChanger;
    }

    @Override
    public PlatformFeedbackStatusChange changePlatformFeedbackStatus(ChangePlatformFeedbackStatusCommand command) {
        if (command.status() == null) {
            throw PlatformFeedbackRequestInvalidException.ofField("status");
        }
        return platformFeedbackStatusChanger.changeStatus(command.feedbackId(), command.status());
    }
}
