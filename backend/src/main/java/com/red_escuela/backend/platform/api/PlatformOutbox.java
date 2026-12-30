package com.red_escuela.backend.platform.api;

import com.red_escuela.backend.platform.entity.PlatformOutboundMessage;
import com.red_escuela.backend.platform.model.OutboxStatus;
import com.red_escuela.backend.platform.repository.PlatformOutboundMessageRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PlatformOutbox {

    private final PlatformOutboundMessageRepository outboundMessageRepository;
    private final Clock clock;

    public PlatformOutbox(PlatformOutboundMessageRepository outboundMessageRepository, Clock clock) {
        this.outboundMessageRepository = outboundMessageRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public UUID enqueue(String type, int schemaVersion, JsonNode payload) {
        PlatformOutboundMessage message = PlatformOutboundMessage.queued(type, schemaVersion, payload.toString(), LocalDateTime.now(clock));
        outboundMessageRepository.save(message);
        return message.getMessageId();
    }

    @Transactional(readOnly = true)
    public Optional<OutboxStatus> statusOf(UUID messageId) {
        return outboundMessageRepository.findByMessageId(messageId).map(PlatformOutboundMessage::status);
    }
}
