package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.OutboundMessage;
import com.red_escuela.backend.platform.domain.OutboxBatch;
import com.red_escuela.backend.platform.entity.PlatformOutboundMessage;
import com.red_escuela.backend.platform.repository.PlatformOutboundMessageRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class OutboxBatchLoader {

    private final PlatformOutboundMessageRepository outboundMessageRepository;
    private final Clock clock;

    public OutboxBatchLoader(PlatformOutboundMessageRepository outboundMessageRepository, Clock clock) {
        this.outboundMessageRepository = outboundMessageRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public OutboxBatch loadNextBatch() {
        List<PlatformOutboundMessage> dispatchable = outboundMessageRepository.findDispatchable(LocalDateTime.now(clock), PageRequest.ofSize(OutboxBatch.MAX_MESSAGES));
        List<OutboundMessage> candidates = dispatchable.stream().map(PlatformOutboundMessage::toOutboundMessage).toList();
        return OutboxBatch.takingFrom(candidates);
    }
}
