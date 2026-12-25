package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.MessageReceiptStatus;
import com.red_escuela.backend.platform.domain.OutboundDeliveryReply;
import com.red_escuela.backend.platform.domain.OutboxBackoff;
import com.red_escuela.backend.platform.domain.OutboxBatch;
import com.red_escuela.backend.platform.domain.OutboundMessage;
import com.red_escuela.backend.platform.entity.PlatformOutboundMessage;
import com.red_escuela.backend.platform.repository.PlatformOutboundMessageRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class OutboxDeliveryRecorder {

    private final PlatformOutboundMessageRepository outboundMessageRepository;
    private final Clock clock;

    public OutboxDeliveryRecorder(PlatformOutboundMessageRepository outboundMessageRepository, Clock clock) {
        this.outboundMessageRepository = outboundMessageRepository;
        this.clock = clock;
    }

    @Transactional
    public void recordDelivery(OutboxBatch batch, OutboundDeliveryReply reply) {
        LocalDateTime now = LocalDateTime.now(clock);
        Map<UUID, PlatformOutboundMessage> sentMessages = messagesOf(batch);
        for (OutboundDeliveryReply.Result result : reply.results()) {
            PlatformOutboundMessage message = sentMessages.get(result.messageId());
            if (message != null) {
                applyResult(message, result, now);
            }
        }
    }

    @Transactional
    public void recordFailure(OutboxBatch batch, String error) {
        LocalDateTime now = LocalDateTime.now(clock);
        for (PlatformOutboundMessage message : messagesOf(batch).values()) {
            LocalDateTime retryAt = now.plus(OutboxBackoff.delayAfterFailedAttempts(message.attemptsIncludingNext()));
            message.scheduleRetry(error, retryAt);
        }
    }

    private Map<UUID, PlatformOutboundMessage> messagesOf(OutboxBatch batch) {
        List<UUID> messageIds = batch.messages().stream().map(OutboundMessage::messageId).toList();
        return outboundMessageRepository.findByMessageIdIn(messageIds).stream()
                .collect(Collectors.toMap(PlatformOutboundMessage::getMessageId, Function.identity()));
    }

    private void applyResult(PlatformOutboundMessage message, OutboundDeliveryReply.Result result, LocalDateTime now) {
        if (result.status() == MessageReceiptStatus.REJECTED) {
            message.markRejected(result.reason());
            return;
        }
        message.markSent(now);
    }
}
