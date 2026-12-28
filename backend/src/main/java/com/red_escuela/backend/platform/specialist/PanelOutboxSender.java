package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.OutboundDeliveryReply;
import com.red_escuela.backend.platform.domain.OutboxBatch;
import com.red_escuela.backend.platform.infrastructure.PanelHeartbeatClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelOutboxSender {

    private static final Logger log = LoggerFactory.getLogger(PanelOutboxSender.class);

    private final OutboxBatchLoader batchLoader;
    private final PanelHeartbeatClient panelClient;
    private final OutboxDeliveryRecorder deliveryRecorder;

    public PanelOutboxSender(OutboxBatchLoader batchLoader, PanelHeartbeatClient panelClient, OutboxDeliveryRecorder deliveryRecorder) {
        this.batchLoader = batchLoader;
        this.panelClient = panelClient;
        this.deliveryRecorder = deliveryRecorder;
    }

    public void sendDueMessages() {
        OutboxBatch batch = batchLoader.loadNextBatch();
        if (batch.isEmpty()) {
            return;
        }
        try {
            OutboundDeliveryReply reply = panelClient.sendMessages(batch);
            deliveryRecorder.recordDelivery(batch, reply);
        } catch (RuntimeException failure) {
            log.warn("No se pudieron enviar {} mensajes al panel central: {}", batch.messages().size(), failure.getMessage());
            deliveryRecorder.recordFailure(batch, failure.getClass().getSimpleName() + ": " + failure.getMessage());
        }
    }
}
