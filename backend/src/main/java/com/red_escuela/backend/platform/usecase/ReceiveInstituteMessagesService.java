package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InboundMessageResult;
import com.red_escuela.backend.platform.domain.ReceiveInstituteMessagesCommand;
import com.red_escuela.backend.platform.specialist.InstituteCredentialAuthenticator;
import com.red_escuela.backend.platform.specialist.InstituteMessageReceiver;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.List;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class ReceiveInstituteMessagesService implements ReceiveInstituteMessagesUseCase {

    private final InstituteCredentialAuthenticator credentialAuthenticator;
    private final InstituteMessageReceiver messageReceiver;

    public ReceiveInstituteMessagesService(InstituteCredentialAuthenticator credentialAuthenticator, InstituteMessageReceiver messageReceiver) {
        this.credentialAuthenticator = credentialAuthenticator;
        this.messageReceiver = messageReceiver;
    }

    @Override
    public List<InboundMessageResult> receiveInstituteMessages(ReceiveInstituteMessagesCommand command) {
        Long instituteId = credentialAuthenticator.authenticate(command.credential());
        return messageReceiver.receiveAll(instituteId, command);
    }
}
