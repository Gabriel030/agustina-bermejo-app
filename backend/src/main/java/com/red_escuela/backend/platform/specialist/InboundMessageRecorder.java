package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.model.InboundMessage;
import com.red_escuela.backend.platform.domain.InboundMessageResult;
import com.red_escuela.backend.platform.domain.InboundMessageStatus;
import com.red_escuela.backend.platform.repository.PlatformInboundMessageRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InboundMessageRecorder {

    private final PlatformInboundMessageRepository inboundMessageRepository;
    private final Clock clock;

    public InboundMessageRecorder(PlatformInboundMessageRepository inboundMessageRepository, Clock clock) {
        this.inboundMessageRepository = inboundMessageRepository;
        this.clock = clock;
    }

    @Transactional
    public InboundMessageResult recordOnce(Long instituteId, InboundMessage message, JsonNode payloadToKeep) {
        int inserted = inboundMessageRepository.insertIfAbsent(
                instituteId,
                message.messageId(),
                message.type(),
                message.schemaVersion(),
                message.createdAt(),
                LocalDateTime.now(clock),
                InboundMessageStatus.NEW.name(),
                payloadToKeep.toString());
        return inserted == 1 ? InboundMessageResult.accepted(message.messageId()) : InboundMessageResult.duplicate(message.messageId());
    }
}
