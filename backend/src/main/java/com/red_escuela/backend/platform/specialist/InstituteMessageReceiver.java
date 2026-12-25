package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InboundMessageResult;
import com.red_escuela.backend.platform.domain.ReceiveInstituteMessagesCommand;
import com.red_escuela.backend.platform.model.InboundMessage;
import com.red_escuela.backend.platform.model.MessageRejectedException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InstituteMessageReceiver {

    private final InboundMessageValidator messageValidator;
    private final InboundMessageRecorder messageRecorder;

    public InstituteMessageReceiver(InboundMessageValidator messageValidator, InboundMessageRecorder messageRecorder) {
        this.messageValidator = messageValidator;
        this.messageRecorder = messageRecorder;
    }

    public List<InboundMessageResult> receiveAll(Long instituteId, ReceiveInstituteMessagesCommand command) {
        List<InboundMessageResult> results = new ArrayList<>();
        for (InboundMessage message : command.messages()) {
            results.add(receiveOne(instituteId, message));
        }
        return results;
    }

    private InboundMessageResult receiveOne(Long instituteId, InboundMessage message) {
        try {
            JsonNode payloadToKeep = messageValidator.validatedPayloadOf(instituteId, message);
            return messageRecorder.recordOnce(instituteId, message, payloadToKeep);
        } catch (MessageRejectedException rejection) {
            return InboundMessageResult.rejected(message.messageId(), rejection.reason());
        }
    }
}
